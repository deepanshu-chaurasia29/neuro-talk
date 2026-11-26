package com.neurotalk.backend.dashboard;

import com.neurotalk.backend.ai.EvaluationData;
import com.neurotalk.backend.answer.InterviewAnswer;
import com.neurotalk.backend.answer.InterviewAnswerRepository;
import com.neurotalk.backend.interview.InterviewQuestion;
import com.neurotalk.backend.interview.InterviewQuestionRepository;
import com.neurotalk.backend.interview.InterviewSession;
import com.neurotalk.backend.interview.InterviewSessionRepository;
import com.neurotalk.backend.speech.SpeechAnalysisData;
import com.google.gson.Gson;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.neurotalk.backend.user.AppUser;

import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardService {
    private final InterviewSessionRepository sessions;
    private final InterviewQuestionRepository questions;
    private final InterviewAnswerRepository answers;
    private final Gson gson = new Gson();

    public DashboardService(InterviewSessionRepository sessions, InterviewQuestionRepository questions,
                            InterviewAnswerRepository answers) {
        this.sessions = sessions;
        this.questions = questions;
        this.answers = answers;
    }

    @Transactional(readOnly = true)
    public DashboardDtos.SummaryResponse summary(AppUser user) {
        List<InterviewSession> all = sessions.findAllByUser_IdOrderByCreatedAtDesc(user.getId());
        List<DashboardDtos.TrendPoint> trend = new ArrayList<>();
        for (InterviewSession session : all) {
            if (session.getStatus() != InterviewSession.Status.COMPLETED) continue;
            List<InterviewQuestion> sessionQuestions = questions.findAllBySession_IdOrderByQuestionOrderAsc(session.getId());
            List<Double> scores = new ArrayList<>();
            List<Double> paces = new ArrayList<>();
            for (InterviewQuestion question : sessionQuestions) {
                answers.findByQuestion_Id(question.getId()).ifPresent(answer -> {
                    EvaluationData evaluation = parse(answer.getEvaluationJson(), EvaluationData.class);
                    if (evaluation != null) scores.add((double) evaluation.score());
                    SpeechAnalysisData speech = parse(answer.getSpeechJson(), SpeechAnalysisData.class);
                    if (speech != null && speech.metrics() != null) {
                        speech.metrics().stream().filter(metric -> "pace".equals(metric.key()) && metric.value() != null)
                                .findFirst().ifPresent(metric -> paces.add(metric.value()));
                    }
                });
            }
            trend.add(new DashboardDtos.TrendPoint(session.getId(), session.getCreatedAt(), average(scores), average(paces)));
        }
        java.util.Collections.reverse(trend);
        long completed = all.stream().filter(s -> s.getStatus() == InterviewSession.Status.COMPLETED).count();
        return new DashboardDtos.SummaryResponse(all.size(), completed, trend);
    }

    private Double average(List<Double> values) {
        return values.isEmpty() ? null : values.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
    }

    private <T> T parse(String json, Class<T> type) {
        if (json == null || json.isBlank()) return null;
        try { return gson.fromJson(json, type); }
        catch (RuntimeException ignored) { return null; }
    }
}
