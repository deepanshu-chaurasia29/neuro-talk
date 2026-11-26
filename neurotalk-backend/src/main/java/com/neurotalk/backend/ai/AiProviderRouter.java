package com.neurotalk.backend.ai;

import com.neurotalk.backend.common.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AiProviderRouter {
    private static final Logger log = LoggerFactory.getLogger(AiProviderRouter.class);

    private final String configuredProvider;
    private final boolean fallbackToDemo;
    private final DemoAiProvider demo;
    private final GeminiAiProvider gemini;

    public AiProviderRouter(
            @Value("${neurotalk.ai.provider:demo}") String configuredProvider,
            @Value("${neurotalk.ai.fallback-to-demo:true}") boolean fallbackToDemo,
            DemoAiProvider demo,
            GeminiAiProvider gemini) {
        this.configuredProvider = configuredProvider;
        this.fallbackToDemo = fallbackToDemo;
        this.demo = demo;
        this.gemini = gemini;
    }

    private AiProvider current() {
        if ("gemini".equalsIgnoreCase(configuredProvider)) return gemini;
        return demo;
    }

    public List<String> generateQuestions(String resumeText, int count) {
        AiProvider provider = current();
        try {
            return provider.generateQuestions(resumeText, count);
        } catch (DomainException exception) {
            if (shouldFallback(provider, exception)) {
                log.warn("Gemini question generation failed ({}). Using local interview-question fallback so the user can continue practicing.",
                        exception.getCode());
                return demo.generateQuestions(resumeText, count);
            }
            throw exception;
        }
    }

    public EvaluationData evaluateAnswer(String question, String resumeText, String transcript) {
        AiProvider provider = current();
        try {
            return provider.evaluateAnswer(question, resumeText, transcript);
        } catch (DomainException exception) {
            if (shouldFallback(provider, exception)) {
                log.warn("Gemini answer evaluation failed ({}). Using transparent local demo feedback.",
                        exception.getCode());
                return demo.evaluateAnswer(question, resumeText, transcript);
            }
            throw exception;
        }
    }

    private boolean shouldFallback(AiProvider provider, DomainException exception) {
        return fallbackToDemo
                && provider == gemini
                && ("AI_PROVIDER_ERROR".equals(exception.getCode())
                    || "AI_PROVIDER_UNAVAILABLE".equals(exception.getCode())
                    || "AI_NOT_CONFIGURED".equals(exception.getCode()));
    }

    public String providerName() { return current().providerName(); }
}
