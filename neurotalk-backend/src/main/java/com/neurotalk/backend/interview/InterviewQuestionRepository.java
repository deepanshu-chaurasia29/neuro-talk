package com.neurotalk.backend.interview;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterviewQuestionRepository extends JpaRepository<InterviewQuestion, String> {
    List<InterviewQuestion> findAllBySession_IdOrderByQuestionOrderAsc(String sessionId);
    Optional<InterviewQuestion> findByIdAndSession_Id(String id, String sessionId);
}
