package com.neurotalk.backend.interview;

import com.neurotalk.backend.ai.AiProviderRouter;
import com.neurotalk.backend.answer.AnswerMapper;
import com.neurotalk.backend.answer.AnswerDtos;
import com.neurotalk.backend.answer.InterviewAnswer;
import com.neurotalk.backend.answer.InterviewAnswerRepository;
import com.neurotalk.backend.common.DomainException;
import com.neurotalk.backend.resume.Resume;
import com.neurotalk.backend.resume.ResumeService;
import com.neurotalk.backend.storage.StorageService;
import com.neurotalk.backend.user.AppUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class SessionService {
    private final InterviewSessionRepository sessions;
    private final InterviewQuestionRepository questions;
    private final InterviewAnswerRepository answers;
    private final ResumeService resumeService;
    private final AiProviderRouter aiProvider;
    private final AnswerMapper answerMapper;
    private final StorageService storage;

    public SessionService(InterviewSessionRepository sessions, InterviewQuestionRepository questions,
                          InterviewAnswerRepository answers, ResumeService resumeService,
                          AiProviderRouter aiProvider, AnswerMapper answerMapper, StorageService storage) {
        this.sessions = sessions;
        this.questions = questions;
        this.answers = answers;
        this.resumeService = resumeService;
        this.aiProvider = aiProvider;
        this.answerMapper = answerMapper;
        this.storage = storage;
    }

    @Transactional
    public SessionDtos.SessionResponse create(AppUser user, SessionDtos.CreateSessionRequest request) {
        if (request.questionCount() != 3 && request.questionCount() != 5) {
            throw DomainException.badRequest("QUESTION_COUNT_INVALID", "Choose either 3 or 5 interview questions.");
        }
        Resume resume = resumeService.findOwned(request.resumeId(), user);
        if (resume.getExtractionStatus() != Resume.ExtractionStatus.DONE || resume.getExtractedText() == null) {
            throw DomainException.conflict("RESUME_NOT_READY", "This resume does not have readable extracted text. Upload a text-based PDF or DOCX resume.");
        }
        List<String> generatedQuestions = aiProvider.generateQuestions(resume.getExtractedText(), request.questionCount());
        if (generatedQuestions.size() < request.questionCount()) {
            throw DomainException.badGateway("AI_QUESTION_COUNT_INVALID", "The AI provider generated fewer questions than requested. Please try again.");
        }
        InterviewSession session = sessions.save(new InterviewSession(user, resume));
        List<InterviewQuestion> created = new ArrayList<>();
        for (int i = 0; i < request.questionCount(); i++) {
            created.add(new InterviewQuestion(session, i + 1, generatedQuestions.get(i)));
        }
        questions.saveAll(created);
        return toSessionResponse(session, created);
    }

    @Transactional(readOnly = true)
    public List<SessionDtos.SessionListItem> list(AppUser user) {
        return sessions.findAllByUser_IdOrderByCreatedAtDesc(user.getId()).stream().map(session -> {
            List<InterviewQuestion> sessionQuestions = questions.findAllBySession_IdOrderByQuestionOrderAsc(session.getId());
            long answered = sessionQuestions.stream().filter(q -> answers.findByQuestion_Id(q.getId()).isPresent()).count();
            return new SessionDtos.SessionListItem(session.getId(), session.getResumeNameSnapshot(),
                    session.getStatus().name(), session.getCreatedAt(), sessionQuestions.size(), (int) answered);
        }).toList();
    }

    @Transactional(readOnly = true)
    public SessionDtos.SessionResponse get(String id, AppUser user) {
        InterviewSession session = findOwned(id, user);
        return toSessionResponse(session, questions.findAllBySession_IdOrderByQuestionOrderAsc(id));
    }

    @Transactional
    public SessionDtos.SessionResponse complete(String id, AppUser user) {
        InterviewSession session = findOwned(id, user);
        if (session.getStatus() == InterviewSession.Status.COMPLETED) {
            return toSessionResponse(session, questions.findAllBySession_IdOrderByQuestionOrderAsc(id));
        }
        List<InterviewQuestion> questionList = questions.findAllBySession_IdOrderByQuestionOrderAsc(id);
        if (questionList.isEmpty()) throw DomainException.conflict("SESSION_EMPTY", "This session has no interview questions.");
        for (InterviewQuestion question : questionList) {
            InterviewAnswer answer = answers.findByQuestion_Id(question.getId())
                    .orElseThrow(() -> DomainException.conflict("SESSION_INCOMPLETE", "Answer every question before completing the session."));
            if (answer.getStatus() != InterviewAnswer.Status.DONE) {
                throw DomainException.conflict("ANSWERS_NOT_READY", "Wait until all answers finish processing before completing the session.");
            }
        }
        session.complete();
        sessions.save(session);
        return toSessionResponse(session, questionList);
    }

    @Transactional(readOnly = true)
    public SessionDtos.ReportResponse report(String id, AppUser user) {
        InterviewSession session = findOwned(id, user);
        List<InterviewQuestion> questionList = questions.findAllBySession_IdOrderByQuestionOrderAsc(id);
        List<SessionDtos.ReportItem> items = questionList.stream().map(question -> {
            SessionDtos.QuestionResponse questionResponse = toQuestionResponse(question);
            AnswerDtos.AnswerResponse answerResponse = answers.findByQuestion_Id(question.getId())
                    .map(answerMapper::toResponse).orElse(null);
            return new SessionDtos.ReportItem(questionResponse, answerResponse);
        }).toList();
        return new SessionDtos.ReportResponse(session.getId(), session.getResumeNameSnapshot(),
                session.getStatus().name(), session.getCreatedAt(), items);
    }

    @Transactional
    public void delete(String id, AppUser user) {
        InterviewSession session = findOwned(id, user);
        List<InterviewQuestion> sessionQuestions = questions.findAllBySession_IdOrderByQuestionOrderAsc(id);
        List<InterviewAnswer> sessionAnswers = answers.findAllByQuestion_Session_Id(id);
        sessionAnswers.forEach(answer -> storage.delete(answer.getAudioFileName()));
        answers.deleteAll(sessionAnswers);
        questions.deleteAll(sessionQuestions);
        sessions.delete(session);
    }

    @Transactional(readOnly = true)
    public InterviewSession findOwned(String id, AppUser user) {
        return sessions.findByIdAndUser_Id(id, user.getId())
                .orElseThrow(() -> DomainException.notFound("SESSION_NOT_FOUND", "Interview session not found."));
    }

    private SessionDtos.SessionResponse toSessionResponse(InterviewSession session, List<InterviewQuestion> questionList) {
        List<SessionDtos.QuestionResponse> questionResponses = questionList.stream().map(this::toQuestionResponse).toList();
        int answeredCount = (int) questionList.stream().filter(q -> answers.findByQuestion_Id(q.getId()).isPresent()).count();
        return new SessionDtos.SessionResponse(session.getId(), session.getResume() == null ? null : session.getResume().getId(),
                session.getResumeNameSnapshot(), session.getStatus().name(), session.getCreatedAt(), questionList.size(),
                answeredCount, questionResponses);
    }

    private SessionDtos.QuestionResponse toQuestionResponse(InterviewQuestion question) {
        String answerId = answers.findByQuestion_Id(question.getId()).map(InterviewAnswer::getId).orElse(null);
        return new SessionDtos.QuestionResponse(question.getId(), question.getQuestionOrder(), question.getText(), answerId);
    }
}
