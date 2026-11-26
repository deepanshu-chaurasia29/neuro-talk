package com.neurotalk.backend.answer;

import com.neurotalk.backend.ai.EvaluationData;
import com.neurotalk.backend.speech.SpeechAnalysisData;

public final class AnswerDtos {
    private AnswerDtos() {}

    public record Stages(String transcription, String evaluation, String speech) {}
    public record AnswerResponse(String id, String questionId, String inputType, String status,
                                 Stages stages, String transcript, EvaluationData evaluation,
                                 SpeechAnalysisData speech, String processingError) {}
}
