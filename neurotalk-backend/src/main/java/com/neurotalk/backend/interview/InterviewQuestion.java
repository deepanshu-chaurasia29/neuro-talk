package com.neurotalk.backend.interview;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

@Entity
@Table(name = "interview_questions", uniqueConstraints = @UniqueConstraint(name = "uk_session_question_order", columnNames = {"session_id", "question_order"}))
public class InterviewQuestion {
    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private InterviewSession session;

    @Column(name = "question_order", nullable = false)
    private int questionOrder;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String text;

    protected InterviewQuestion() {}

    public InterviewQuestion(InterviewSession session, int questionOrder, String text) {
        this.id = UUID.randomUUID().toString();
        this.session = session;
        this.questionOrder = questionOrder;
        this.text = text;
    }

    @PrePersist
    void beforeInsert() { if (id == null) id = UUID.randomUUID().toString(); }

    public String getId() { return id; }
    public InterviewSession getSession() { return session; }
    public int getQuestionOrder() { return questionOrder; }
    public String getText() { return text; }
}
