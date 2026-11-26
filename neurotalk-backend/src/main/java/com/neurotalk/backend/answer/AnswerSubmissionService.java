package com.neurotalk.backend.answer;

import com.neurotalk.backend.common.DomainException;
import com.neurotalk.backend.interview.InterviewQuestion;
import com.neurotalk.backend.interview.InterviewQuestionRepository;
import com.neurotalk.backend.interview.InterviewSession;
import com.neurotalk.backend.storage.StorageService;
import com.neurotalk.backend.user.AppUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

@Service
public class AnswerSubmissionService {
    private final InterviewQuestionRepository questions;
    private final InterviewAnswerRepository answers;
    private final StorageService storage;
    private final long maxAudioBytes;

    public AnswerSubmissionService(InterviewQuestionRepository questions, InterviewAnswerRepository answers,
                                   StorageService storage,
                                   @Value("${neurotalk.storage.audio-max-bytes:26214400}") long maxAudioBytes) {
        this.questions = questions;
        this.answers = answers;
        this.storage = storage;
        this.maxAudioBytes = maxAudioBytes;
    }

    @Transactional
    public InterviewAnswer create(String sessionId, String questionId, MultipartFile audio, String text, AppUser user) {
        InterviewQuestion question = questions.findByIdAndSession_Id(questionId, sessionId)
                .orElseThrow(() -> DomainException.notFound("QUESTION_NOT_FOUND", "Question not found in this interview session."));
        InterviewSession session = question.getSession();
        if (!session.getUser().getId().equals(user.getId())) {
            throw DomainException.notFound("QUESTION_NOT_FOUND", "Question not found in this interview session.");
        }
        if (session.getStatus() != InterviewSession.Status.IN_PROGRESS) {
            throw DomainException.conflict("SESSION_NOT_ACTIVE", "This interview session is already completed.");
        }
        var previousAnswer = answers.findByQuestion_Id(questionId);
        if (previousAnswer.isPresent()) {
            InterviewAnswer previous = previousAnswer.get();
            if (previous.getStatus() != InterviewAnswer.Status.FAILED) {
                throw DomainException.conflict("ANSWER_ALREADY_SUBMITTED", "An answer has already been submitted for this question.");
            }
            // A failed processing attempt can be replaced after the user refreshes the session.
            storage.delete(previous.getAudioFileName());
            answers.delete(previous);
            answers.flush();
        }

        boolean hasAudio = audio != null && !audio.isEmpty();
        boolean hasText = text != null && !text.trim().isEmpty();
        if (hasAudio == hasText) {
            throw DomainException.badRequest("ANSWER_INPUT_INVALID", "Submit either an audio recording or a typed answer.");
        }

        InterviewAnswer answer;
        if (hasAudio) {
            if (audio.getSize() > maxAudioBytes) throw DomainException.badRequest("AUDIO_TOO_LARGE", "Audio recordings must be 25 MB or smaller.");
            String original = audio.getOriginalFilename() == null ? "answer.webm" : audio.getOriginalFilename();
            String lower = original.toLowerCase(Locale.ROOT);
            String ext = lower.endsWith(".wav") ? ".wav" : lower.endsWith(".mp3") ? ".mp3" : ".webm";
            String relativePath;
            try { relativePath = storage.save("answers", UUID.randomUUID() + ext, audio.getBytes()); }
            catch (IOException exception) { throw new IllegalStateException("Could not read audio recording.", exception); }
            answer = new InterviewAnswer(question, InterviewAnswer.InputType.AUDIO, relativePath, null);
        } else {
            String cleaned = text.trim();
            if (cleaned.length() < 10) throw DomainException.badRequest("ANSWER_TOO_SHORT", "Please provide a longer answer before submitting.");
            if (cleaned.length() > 12000) throw DomainException.badRequest("ANSWER_TOO_LONG", "Typed answers must be 12,000 characters or less.");
            answer = new InterviewAnswer(question, InterviewAnswer.InputType.TEXT, null, cleaned);
        }
        return answers.save(answer);
    }
}
