package com.neurotalk.backend.answer;

import com.google.gson.Gson;
import com.neurotalk.backend.ai.AiProviderRouter;
import com.neurotalk.backend.ai.EvaluationData;
import com.neurotalk.backend.common.DomainException;
import com.neurotalk.backend.speech.SpeechAnalysisClient;
import com.neurotalk.backend.speech.SpeechAnalysisData;
import com.neurotalk.backend.storage.StorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AnswerProcessingService {
    private final InterviewAnswerRepository answers;
    private final SpeechAnalysisClient speechClient;
    private final AiProviderRouter aiProvider;
    private final StorageService storage;
    private final Gson gson = new Gson();

    public AnswerProcessingService(InterviewAnswerRepository answers, SpeechAnalysisClient speechClient,
                                   AiProviderRouter aiProvider, StorageService storage) {
        this.answers = answers;
        this.speechClient = speechClient;
        this.aiProvider = aiProvider;
        this.storage = storage;
    }

    @Transactional
    public void process(String answerId) {
        InterviewAnswer answer = answers.findById(answerId).orElse(null);
        if (answer == null || answer.getStatus() != InterviewAnswer.Status.PROCESSING) return;

        String transcript = answer.getTranscript();
        if (answer.getInputType() == InterviewAnswer.InputType.AUDIO) {
            try {
                byte[] audio = storage.read(answer.getAudioFileName());
                SpeechAnalysisData speech = speechClient.analyze(audio,
                        answer.getAudioFileName().substring(answer.getAudioFileName().lastIndexOf('/') + 1), "audio/webm");
                transcript = speech.transcript();
                answer.setTranscript(transcript);
                answer.setSpeechJson(gson.toJson(speech));
                answer.setTranscriptionStage("DONE");
                answer.setSpeechStage("DONE");
            } catch (Exception exception) {
                answer.setTranscriptionStage("FAILED");
                answer.setSpeechStage("FAILED");
                answer.setEvaluationStage("SKIPPED");
                answer.setStatus(InterviewAnswer.Status.FAILED);
                answer.setProcessingError(exception.getMessage());
                answer.setTranscript("Audio was saved, but transcription and speech analysis could not be completed. Start the Python speech-service and submit the answer again.");
                answer.setUpdatedAt(Instant.now());
                answers.save(answer);
                return;
            }
        }

        try {
            String questionText = answer.getQuestion().getText();
            String resumeText = answer.getQuestion().getSession().getResumeTextSnapshot();
            EvaluationData evaluation = aiProvider.evaluateAnswer(questionText, resumeText, transcript);
            answer.setEvaluationJson(gson.toJson(evaluation));
            answer.setEvaluationStage("DONE");
            answer.setStatus(InterviewAnswer.Status.DONE);
            answer.setProcessingError(null);
        } catch (Exception exception) {
            answer.setEvaluationStage("FAILED");
            answer.setStatus(InterviewAnswer.Status.FAILED);
            answer.setProcessingError(exception.getMessage());
        }
        answer.setUpdatedAt(Instant.now());
        answers.save(answer);
    }
}
