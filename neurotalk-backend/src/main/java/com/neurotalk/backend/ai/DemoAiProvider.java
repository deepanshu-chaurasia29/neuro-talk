package com.neurotalk.backend.ai;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class DemoAiProvider implements AiProvider {
    @Override
    public List<String> generateQuestions(String resumeText, int questionCount) {
        String resumeHint = resumeText == null ? "your experience" : resumeText.replaceAll("\\s+", " ").trim();
        String context = resumeHint.length() > 160 ? resumeHint.substring(0, 160) + "…" : resumeHint;
        List<String> questions = new ArrayList<>(List.of(
                "Walk me through the most relevant project or experience on your resume. What was your specific contribution?",
                "Choose one technical skill mentioned in your resume. Describe a real situation where you used it and the result.",
                "Describe a difficult problem from your project or experience. How did you investigate and solve it?",
                "Which design or technical decision in your project did you make, and what alternatives did you consider?",
                "What would you improve in the project or work described in your resume if you had another week?"
        ));
        if (!context.isBlank()) {
            questions.set(0, "Your resume mentions: '" + context + "'. Which part best represents your contribution, and why?");
        }
        return questions.subList(0, Math.min(questionCount, questions.size()));
    }

    @Override
    public EvaluationData evaluateAnswer(String question, String resumeText, String transcript) {
        String answer = transcript == null ? "" : transcript.trim();
        int words = answer.isBlank() ? 0 : answer.split("\\s+").length;
        int relevance = words < 8 ? 1 : Math.min(5, 2 + (answer.toLowerCase().contains("project") || answer.toLowerCase().contains("because") ? 2 : 1));
        int clarity = words < 12 ? 2 : Math.min(5, 3 + (answer.contains(".") ? 1 : 0));
        int completeness = words < 20 ? 2 : words < 55 ? 3 : 4;
        int evidence = answer.matches("(?is).*\\b\\d+(%| users| ms| seconds| days| months)?\\b.*") ? 4 : 2;
        int score = Math.max(1, Math.min(10, Math.round((relevance + clarity + completeness + evidence) / 2.0f)));
        return new EvaluationData(
                score,
                Map.of("relevance", relevance, "clarity", clarity, "completeness", completeness, "evidence", evidence),
                words >= 12 ? List.of("You provided an answer rather than leaving the question unanswered.") : List.of("You attempted the question."),
                List.of("Add a specific example from your own work.", "Explain the result or impact of your action."),
                List.of("Local demo evaluation is enabled. Configure GEMINI_API_KEY and AI_PROVIDER=gemini for model-based feedback.",
                        "A useful structure is context, your action, the result, and what you learned."));
    }

    @Override
    public String providerName() { return "demo"; }
}
