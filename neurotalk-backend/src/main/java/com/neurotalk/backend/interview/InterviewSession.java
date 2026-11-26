package com.neurotalk.backend.interview;

import com.neurotalk.backend.resume.Resume;
import com.neurotalk.backend.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "interview_sessions")
public class InterviewSession {
    public enum Status { IN_PROGRESS, COMPLETED }

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id")
    private Resume resume;

    @Column(name = "resume_name_snapshot", nullable = false, length = 255)
    private String resumeNameSnapshot;

    @Column(name = "resume_text_snapshot", columnDefinition = "LONGTEXT")
    private String resumeTextSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected InterviewSession() {}

    public InterviewSession(AppUser user, Resume resume) {
        this.id = UUID.randomUUID().toString();
        this.user = user;
        this.resume = resume;
        this.resumeNameSnapshot = resume.getFileName();
        this.resumeTextSnapshot = resume.getExtractedText();
        this.status = Status.IN_PROGRESS;
    }

    @PrePersist
    void beforeInsert() {
        if (id == null) id = UUID.randomUUID().toString();
        if (createdAt == null) createdAt = Instant.now();
    }

    public void complete() {
        this.status = Status.COMPLETED;
        this.completedAt = Instant.now();
    }

    public void unlinkResume() { this.resume = null; }

    public String getId() { return id; }
    public AppUser getUser() { return user; }
    public Resume getResume() { return resume; }
    public String getResumeNameSnapshot() { return resumeNameSnapshot; }
    public String getResumeTextSnapshot() { return resumeTextSnapshot; }
    public Status getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
}
