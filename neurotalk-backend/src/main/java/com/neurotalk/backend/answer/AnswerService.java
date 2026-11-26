package com.neurotalk.backend.answer;

import com.neurotalk.backend.common.DomainException;
import com.neurotalk.backend.storage.StorageService;
import com.neurotalk.backend.user.AppUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;

@Service
public class AnswerService {
    private final InterviewAnswerRepository answers;
    private final AnswerMapper mapper;
    private final AnswerProcessingLauncher processingLauncher;
    private final AnswerSubmissionService submissionService;
    private final StorageService storage;

    public AnswerService(InterviewAnswerRepository answers, AnswerMapper mapper,
                         AnswerProcessingLauncher processingLauncher, AnswerSubmissionService submissionService,
                         StorageService storage) {
        this.answers = answers;
        this.mapper = mapper;
        this.processingLauncher = processingLauncher;
        this.submissionService = submissionService;
        this.storage = storage;
    }

    public AnswerDtos.AnswerResponse submit(String sessionId, String questionId, MultipartFile audio,
                                           String text, AppUser user) {
        InterviewAnswer answer = submissionService.create(sessionId, questionId, audio, text, user);
        // Submission transaction has committed before the asynchronous worker starts.
        processingLauncher.launch(answer.getId());
        return mapper.toResponse(answer);
    }

    @Transactional(readOnly = true)
    public AnswerDtos.AnswerResponse get(String id, AppUser user) {
        return mapper.toResponse(findOwned(id, user));
    }

    @Transactional(readOnly = true)
    public AudioFile getAudio(String id, AppUser user) {
        InterviewAnswer answer = findOwned(id, user);
        if (answer.getAudioFileName() == null) throw DomainException.notFound("AUDIO_NOT_FOUND", "This answer has no audio recording.");
        byte[] bytes = storage.read(answer.getAudioFileName());
        String extension = answer.getAudioFileName().toLowerCase(Locale.ROOT);
        String contentType = extension.endsWith(".wav") ? "audio/wav" : extension.endsWith(".mp3") ? "audio/mpeg" : "audio/webm";
        return new AudioFile(bytes, contentType);
    }

    @Transactional(readOnly = true)
    public InterviewAnswer findOwned(String id, AppUser user) {
        return answers.findByIdAndQuestion_Session_User_Id(id, user.getId())
                .orElseThrow(() -> DomainException.notFound("ANSWER_NOT_FOUND", "Answer not found."));
    }

    public record AudioFile(byte[] bytes, String contentType) {}
}
