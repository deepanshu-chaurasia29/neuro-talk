package com.neurotalk.backend.ai;

import java.util.List;

public interface AiProvider {
    List<String> generateQuestions(String resumeText, int questionCount);
    EvaluationData evaluateAnswer(String question, String resumeText, String transcript);
    String providerName();
}
