package com.neurotalk.backend.answer;

import com.google.gson.Gson;
import com.neurotalk.backend.ai.EvaluationData;
import com.neurotalk.backend.speech.SpeechAnalysisData;
import org.springframework.stereotype.Component;

@Component
public class AnswerMapper {
    private final Gson gson = new Gson();

    public AnswerDtos.AnswerResponse toResponse(InterviewAnswer answer) {
        EvaluationData evaluation = parse(answer.getEvaluationJson(), EvaluationData.class);
        SpeechAnalysisData speech = parse(answer.getSpeechJson(), SpeechAnalysisData.class);
        return new AnswerDtos.AnswerResponse(
                answer.getId(), answer.getQuestion().getId(), answer.getInputType().name(), answer.getStatus().name(),
                new AnswerDtos.Stages(answer.getTranscriptionStage(), answer.getEvaluationStage(), answer.getSpeechStage()),
                answer.getTranscript(), evaluation, speech, answer.getProcessingError());
    }

    private <T> T parse(String json, Class<T> type) {
        if (json == null || json.isBlank()) return null;
        try { return gson.fromJson(json, type); }
        catch (RuntimeException ignored) { return null; }
    }
}
