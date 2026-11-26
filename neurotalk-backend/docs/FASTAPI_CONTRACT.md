# NeuroTalk speech-service contract

The Java backend calls this local service for recorded answers. It is included as a separate process because speech transcription and acoustic analysis are Python workloads.

## Run

1. Use Python 3.11 or 3.12.
2. Install FFmpeg and make sure `ffmpeg` is available in PATH.
3. From `speech-service/`, create and activate a virtual environment.
4. Run `pip install -r requirements.txt`.
5. Run `uvicorn main:app --host 127.0.0.1 --port 8000`.

The first recorded answer downloads the configured faster-whisper model. The default model is `small`, running on CPU with `int8`. You can change it with environment variables shown in `.env.example`.

## Endpoints

- `GET /health` returns service status.
- `POST /analyze` accepts `multipart/form-data` with a `file` field. Supported browser recordings are generally WebM/Opus. FFmpeg converts the upload to 16 kHz mono WAV for analysis.

Response shape:

```json
{
  "transcript": "I built the API and added authentication.",
  "durationSec": 12.4,
  "metrics": [
    {"key":"pace","label":"Speaking pace","value":128.0,"unit":"words/min","quality":"ok"},
    {"key":"fillers","label":"Filler words","value":2,"unit":"count","quality":"ok"},
    {"key":"pauses","label":"Pauses","value":1,"unit":"pauses > 0.7 s","quality":"ok"},
    {"key":"pitch","label":"Pitch variation","value":24.1,"unit":"Hz (std. dev.)","quality":"ok"},
    {"key":"energy","label":"Voice energy","value":-19.2,"unit":"dBFS","quality":"ok"}
  ],
  "fillers": [{"t":3.2,"word":"um"}],
  "pauses": [{"start":6.0,"end":7.1}]
}
```

Metric values are omitted as `null` and marked `quality: unavailable` when they cannot be estimated reliably. These are measurable properties of an audio recording, not a prediction of personality or confidence. Background noise, microphone distance, accent, and recording quality can affect results.
