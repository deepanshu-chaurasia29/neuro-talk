package com.neurotalk.backend.interview;

import com.neurotalk.backend.answer.AnswerDtos;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;

public final class SessionDtos {
    private SessionDtos() {}

    public record CreateSessionRequest(@NotBlank String resumeId, @Min(3) @Max(5) int questionCount) {}
    public record QuestionResponse(String id, int order, String text, String answerId) {}
    public record SessionResponse(String id, String resumeId, String resumeName, String status,
                                   Instant createdAt, int questionCount, int answeredCount,
                                   List<QuestionResponse> questions) {}
    public record SessionListItem(String id, String resumeName, String status, Instant createdAt,
                                  int questionCount, int answeredCount) {}
    public record ReportItem(QuestionResponse question, AnswerDtos.AnswerResponse answer) {}
    public record ReportResponse(String id, String resumeName, String status, Instant createdAt,
                                 List<ReportItem> items) {}
}
