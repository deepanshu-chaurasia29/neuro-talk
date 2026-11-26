"""NeuroTalk speech analysis service.

The Spring Boot API sends a recorded audio file to POST /analyze.
This service returns a transcript and observable acoustic measures only.
"""

from __future__ import annotations

import os
import re
import shutil
import subprocess
import tempfile
from functools import lru_cache
from pathlib import Path
from typing import Any

import librosa
import numpy as np
from faster_whisper import WhisperModel
from fastapi import FastAPI, File, HTTPException, UploadFile
from fastapi.middleware.cors import CORSMiddleware

app = FastAPI(title="NeuroTalk Speech Analysis", version="1.0.0")
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:8080"],
    allow_credentials=False,
    allow_methods=["GET", "POST"],
    allow_headers=["*"],
)

MODEL_NAME = os.getenv("WHISPER_MODEL", "small")
MODEL_DEVICE = os.getenv("WHISPER_DEVICE", "cpu")
MODEL_COMPUTE_TYPE = os.getenv("WHISPER_COMPUTE_TYPE", "int8")
MAX_AUDIO_BYTES = int(os.getenv("MAX_AUDIO_BYTES", str(25 * 1024 * 1024)))
PAUSE_THRESHOLD_SEC = float(os.getenv("PAUSE_THRESHOLD_SEC", "0.7"))
FILLERS = {"um", "uh", "erm", "er", "ah", "hmm", "mm"}


@lru_cache(maxsize=1)
def get_model() -> WhisperModel:
    return WhisperModel(MODEL_NAME, device=MODEL_DEVICE, compute_type=MODEL_COMPUTE_TYPE)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP", "service": "neurotalk-speech-service"}


def convert_to_wav(source: Path, destination: Path) -> None:
    ffmpeg = shutil.which("ffmpeg")
    if ffmpeg is None:
        raise RuntimeError("FFmpeg is not installed. Install FFmpeg and add it to PATH.")
    completed = subprocess.run(
        [ffmpeg, "-y", "-i", str(source), "-ac", "1", "-ar", "16000", str(destination)],
        capture_output=True,
        text=True,
        timeout=90,
        check=False,
    )
    if completed.returncode != 0 or not destination.exists():
        raise RuntimeError("Could not decode the uploaded audio recording.")


def safe_round(value: float | None, digits: int = 2) -> float | None:
    if value is None or not np.isfinite(value):
        return None
    return round(float(value), digits)


def unavailable_metric(key: str, label: str, unit: str, note: str) -> dict[str, Any]:
    return {"key": key, "label": label, "value": None, "unit": unit, "quality": "unavailable", "note": note}


def analyse_wav(wav_path: Path, transcript: str, timed_words: list[dict[str, Any]]) -> dict[str, Any]:
    audio, sample_rate = librosa.load(wav_path, sr=16000, mono=True)
    duration = float(len(audio) / sample_rate) if sample_rate else 0.0
    normalized_words = [
        {"word": str(item.get("word", "")).strip().strip(".,!?;:\"'()[]{}").lower(),
         "start": float(item.get("start", 0.0)), "end": float(item.get("end", 0.0))}
        for item in timed_words if str(item.get("word", "")).strip()
    ]
    normalized_words = [item for item in normalized_words if item["end"] >= item["start"]]

    transcript_tokens = re.findall(r"[a-zA-Z']+", transcript.lower())
    filler_count = sum(1 for token in transcript_tokens if token in FILLERS)
    filler_events = [
        {"t": safe_round(item["start"]), "word": item["word"]}
        for item in normalized_words if item["word"] in FILLERS
    ]

    pauses: list[dict[str, float]] = []
    for previous, current in zip(normalized_words, normalized_words[1:]):
        gap = current["start"] - previous["end"]
        if gap >= PAUSE_THRESHOLD_SEC:
            pauses.append({"start": safe_round(previous["end"]), "end": safe_round(current["start"])})

    word_count = len(transcript_tokens)
    if duration >= 2.0 and word_count > 0:
        pace = round(word_count / duration * 60.0, 1)
        pace_metric = {"key": "pace", "label": "Speaking pace", "value": pace,
                       "unit": "words/min", "quality": "ok"}
    else:
        pace_metric = unavailable_metric("pace", "Speaking pace", "words/min", "Recording is too short for a useful pace estimate.")

    fillers_metric = {"key": "fillers", "label": "Filler words", "value": filler_count,
                      "unit": "count", "quality": "ok"}
    pauses_metric = {"key": "pauses", "label": "Pauses", "value": len(pauses),
                     "unit": f"pauses > {PAUSE_THRESHOLD_SEC:.1f} s", "quality": "ok"}

    pitch_metric = unavailable_metric("pitch", "Pitch variation", "Hz (std. dev.)", "Pitch could not be estimated reliably from this recording.")
    energy_metric = unavailable_metric("energy", "Voice energy", "dB", "Voice energy could not be estimated reliably from this recording.")

    if duration >= 2.0 and len(audio) > 2048:
        try:
            f0, voiced_flag, voiced_prob = librosa.pyin(
                audio, fmin=65, fmax=500, sr=sample_rate,
                frame_length=2048, hop_length=256,
            )
            valid_f0 = f0[np.isfinite(f0)] if f0 is not None else np.array([])
            if valid_f0.size >= 5:
                pitch_std = float(np.std(valid_f0))
                pitch_metric = {"key": "pitch", "label": "Pitch variation", "value": safe_round(pitch_std),
                                "unit": "Hz (std. dev.)", "quality": "ok"}
        except Exception:
            pass

        rms = float(np.sqrt(np.mean(np.square(audio)))) if audio.size else 0.0
        if rms > 0.0001:
            db = 20.0 * np.log10(rms)
            energy_metric = {"key": "energy", "label": "Voice energy", "value": safe_round(float(db)),
                             "unit": "dBFS", "quality": "ok"}
        elif rms > 0.00001:
            energy_metric = {"key": "energy", "label": "Voice energy", "value": safe_round(20.0 * np.log10(rms)),
                             "unit": "dBFS", "quality": "low", "note": "The recording level is very low; treat this value cautiously."}

    return {
        "transcript": transcript,
        "durationSec": safe_round(duration),
        "metrics": [pace_metric, fillers_metric, pauses_metric, pitch_metric, energy_metric],
        "fillers": filler_events,
        "pauses": pauses,
    }


@app.post("/analyze")
async def analyze(file: UploadFile = File(...)) -> dict[str, Any]:
    if not file.filename:
        raise HTTPException(status_code=400, detail="Audio filename is required.")
    payload = await file.read()
    if not payload:
        raise HTTPException(status_code=400, detail="The uploaded audio file is empty.")
    if len(payload) > MAX_AUDIO_BYTES:
        raise HTTPException(status_code=413, detail="Audio file is too large.")

    suffix = Path(file.filename).suffix or ".webm"
    try:
        with tempfile.TemporaryDirectory(prefix="neurotalk-audio-") as temp_dir:
            temp_path = Path(temp_dir)
            source = temp_path / f"source{suffix}"
            wav_path = temp_path / "normalized.wav"
            source.write_bytes(payload)
            convert_to_wav(source, wav_path)

            model = get_model()
            segments, info = model.transcribe(
                str(wav_path), beam_size=5, word_timestamps=True,
                vad_filter=True, condition_on_previous_text=False,
            )
            segment_list = list(segments)
            transcript = " ".join(segment.text.strip() for segment in segment_list).strip()
            timed_words: list[dict[str, Any]] = []
            for segment in segment_list:
                for word in segment.words or []:
                    timed_words.append({"word": word.word, "start": word.start, "end": word.end})

            if not transcript:
                raise HTTPException(status_code=422, detail="No speech could be transcribed from this recording.")
            return analyse_wav(wav_path, transcript, timed_words)
    except HTTPException:
        raise
    except subprocess.TimeoutExpired:
        raise HTTPException(status_code=504, detail="Audio conversion took too long.")
    except Exception as exc:
        raise HTTPException(status_code=500, detail=f"Speech analysis failed: {type(exc).__name__}") from exc
