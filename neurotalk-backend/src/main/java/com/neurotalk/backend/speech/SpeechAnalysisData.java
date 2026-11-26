package com.neurotalk.backend.speech;

import java.util.List;

public record SpeechAnalysisData(
        String transcript,
        Double durationSec,
        List<SpeechMetric> metrics,
        List<FillerEvent> fillers,
        List<PauseEvent> pauses) {

    public record SpeechMetric(String key, String label, Double value, String unit, String quality, String note) {}
    public record FillerEvent(double t, String word) {}
    public record PauseEvent(double start, double end) {}
}
