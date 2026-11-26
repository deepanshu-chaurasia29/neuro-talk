package com.neurotalk.backend.ai;

import java.util.List;
import java.util.Map;

public record EvaluationData(
        int score,
        Map<String, Integer> criteria,
        List<String> strengths,
        List<String> improvements,
        List<String> suggestions) {
}
