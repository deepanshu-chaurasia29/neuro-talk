package com.neurotalk.backend.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, String> {
    List<Resume> findAllByUser_IdOrderByUploadedAtDesc(String userId);
    Optional<Resume> findByIdAndUser_Id(String id, String userId);
}
