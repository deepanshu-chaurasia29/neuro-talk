package com.neurotalk.backend.answer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterviewAnswerRepository extends JpaRepository<InterviewAnswer, String> {
    Optional<InterviewAnswer> findByIdAndQuestion_Session_User_Id(String id, String userId);
    Optional<InterviewAnswer> findByQuestion_Id(String questionId);
    List<InterviewAnswer> findAllByQuestion_Session_Id(String sessionId);
}
