package com.neurotalk.backend.answer;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class AnswerProcessingLauncher {
    private final AnswerProcessingService processingService;

    public AnswerProcessingLauncher(AnswerProcessingService processingService) {
        this.processingService = processingService;
    }

    @Async("answerProcessingExecutor")
    public void launch(String answerId) {
        processingService.process(answerId);
    }
}
