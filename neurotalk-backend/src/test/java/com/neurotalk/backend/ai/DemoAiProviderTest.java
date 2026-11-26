package com.neurotalk.backend.ai;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DemoAiProviderTest {
    private final DemoAiProvider provider = new DemoAiProvider();

    @Test
    void generatesRequestedNumberOfQuestions() {
        var questions = provider.generateQuestions("Projects: SecureBank, Spring Boot, MySQL", 3);
        assertThat(questions).hasSize(3);
        assertThat(questions.getFirst()).contains("SecureBank");
    }

    @Test
    void evaluationContainsAllFourCriteriaAndDoesNotExceedTen() {
        EvaluationData result = provider.evaluateAnswer(
                "Explain your project", "Spring Boot, MySQL",
                "I built a Spring Boot project with MySQL and improved API response time by 20 percent.");

        assertThat(result.score()).isBetween(0, 10);
        assertThat(result.criteria().keySet()).containsExactlyInAnyOrderElementsOf(
                Set.of("relevance", "clarity", "completeness", "evidence"));
        assertThat(result.strengths()).isNotEmpty();
        assertThat(result.suggestions()).anyMatch(s -> s.contains("demo"));
    }
}
