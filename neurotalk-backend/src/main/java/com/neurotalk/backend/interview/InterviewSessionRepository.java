package com.neurotalk.backend.interview;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterviewSessionRepository extends JpaRepository<InterviewSession, String> {
    List<InterviewSession> findAllByUser_IdOrderByCreatedAtDesc(String userId);
    Optional<InterviewSession> findByIdAndUser_Id(String id, String userId);
    List<InterviewSession> findAllByResume_IdAndUser_Id(String resumeId, String userId);
}
