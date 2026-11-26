package com.neurotalk.backend.answer;

import com.neurotalk.backend.interview.InterviewQuestion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "interview_answers", uniqueConstraints = @UniqueConstraint(name = "uk_answer_question", columnNames = "question_id"))
public class InterviewAnswer {
    public enum InputType { AUDIO, TEXT }
    public enum Status { PROCESSING, DONE, FAILED }

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false, unique = true)
    private InterviewQuestion question;

    @Enumerated(EnumType.STRING)
    @Column(name = "input_type", nullable = false, length = 10)
    private InputType inputType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(name = "audio_file_name", length = 255)
    private String audioFileName;

    @Column(name = "transcript", columnDefinition = "LONGTEXT")
    private String transcript;

    @Column(name = "evaluation_json", columnDefinition = "LONGTEXT")
    private String evaluationJson;

    @Column(name = "speech_json", columnDefinition = "LONGTEXT")
    private String speechJson;

    @Column(name = "transcription_stage", nullable = false, length = 20)
    private String transcriptionStage;

    @Column(name = "evaluation_stage", nullable = false, length = 20)
    private String evaluationStage;

    @Column(name = "speech_stage", nullable = false, length = 20)
    private String speechStage;

    @Column(name = "processing_error", length = 1000)
    private String processingError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InterviewAnswer() {}

    public InterviewAnswer(InterviewQuestion question, InputType inputType, String audioFileName, String transcript) {
        this.id = UUID.randomUUID().toString();
        this.question = question;
        this.inputType = inputType;
        this.audioFileName = audioFileName;
        this.transcript = transcript;
        this.status = Status.PROCESSING;
        this.transcriptionStage = inputType == InputType.TEXT ? "SKIPPED" : "PENDING";
        this.evaluationStage = "PENDING";
        this.speechStage = inputType == InputType.TEXT ? "SKIPPED" : "PENDING";
    }

    @PrePersist
    void beforeInsert() {
        Instant now = Instant.now();
        if (id == null) id = UUID.randomUUID().toString();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    public void setTranscript(String transcript) { this.transcript = transcript; }
    public void setEvaluationJson(String evaluationJson) { this.evaluationJson = evaluationJson; }
    public void setSpeechJson(String speechJson) { this.speechJson = speechJson; }
    public void setTranscriptionStage(String value) { this.transcriptionStage = value; }
    public void setEvaluationStage(String value) { this.evaluationStage = value; }
    public void setSpeechStage(String value) { this.speechStage = value; }
    public void setStatus(Status status) { this.status = status; }
    public void setProcessingError(String value) { this.processingError = value; }
    public void setUpdatedAt(Instant value) { this.updatedAt = value; }

    public String getId() { return id; }
    public InterviewQuestion getQuestion() { return question; }
    public InputType getInputType() { return inputType; }
    public Status getStatus() { return status; }
    public String getAudioFileName() { return audioFileName; }
    public String getTranscript() { return transcript; }
    public String getEvaluationJson() { return evaluationJson; }
    public String getSpeechJson() { return speechJson; }
    public String getTranscriptionStage() { return transcriptionStage; }
    public String getEvaluationStage() { return evaluationStage; }
    public String getSpeechStage() { return speechStage; }
    public String getProcessingError() { return processingError; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
