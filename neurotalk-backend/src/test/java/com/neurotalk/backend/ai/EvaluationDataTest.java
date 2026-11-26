package com.neurotalk.backend.ai;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class EvaluationDataTest {
    @Test
    void evaluationCanBeStoredAndRestoredAsJson() {
        Gson gson = new Gson();
        EvaluationData original = new EvaluationData(8,
                Map.of("relevance", 5, "clarity", 4, "completeness", 4, "evidence", 3),
                java.util.List.of("Clear role"), java.util.List.of("Add metrics"), java.util.List.of("Use STAR"));

        EvaluationData restored = gson.fromJson(gson.toJson(original), EvaluationData.class);
        assertThat(restored.score()).isEqualTo(8);
        assertThat(restored.criteria().get("relevance")).isEqualTo(5);
        assertThat(restored.strengths()).containsExactly("Clear role");
    }
}
