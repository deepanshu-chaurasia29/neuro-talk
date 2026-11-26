package com.neurotalk.backend.resume;

import com.neurotalk.backend.common.DomainException;
import com.neurotalk.backend.interview.InterviewSession;
import com.neurotalk.backend.interview.InterviewSessionRepository;
import com.neurotalk.backend.storage.StorageService;
import com.neurotalk.backend.user.AppUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ResumeService {
    private final ResumeRepository resumes;
    private final InterviewSessionRepository sessions;
    private final StorageService storage;
    private final ResumeTextExtractor extractor;
    private final long maxBytes;

    public ResumeService(ResumeRepository resumes, InterviewSessionRepository sessions, StorageService storage,
                         ResumeTextExtractor extractor,
                         @Value("${neurotalk.storage.resume-max-bytes:5242880}") long maxBytes) {
        this.resumes = resumes;
        this.sessions = sessions;
        this.storage = storage;
        this.extractor = extractor;
        this.maxBytes = maxBytes;
    }

    @Transactional(readOnly = true)
    public List<ResumeDtos.ResumeListItem> list(AppUser user) {
        return resumes.findAllByUser_IdOrderByUploadedAtDesc(user.getId()).stream().map(this::listItem).toList();
    }

    @Transactional
    public ResumeDtos.ResumeResponse upload(AppUser user, MultipartFile file) {
        if (file == null || file.isEmpty()) throw DomainException.badRequest("RESUME_INVALID", "Choose a resume file first.");
        if (file.getSize() > maxBytes) throw DomainException.badRequest("FILE_TOO_LARGE", "Resume files must be 5 MB or smaller.");
        String originalName = file.getOriginalFilename() == null ? "resume" : file.getOriginalFilename().trim();
        String lower = originalName.toLowerCase(Locale.ROOT);
        String extension = lower.endsWith(".pdf") ? ".pdf" : lower.endsWith(".docx") ? ".docx" : null;
        if (extension == null) throw DomainException.badRequest("RESUME_INVALID", "Only PDF and DOCX resume files are supported.");

        byte[] bytes;
        try { bytes = file.getBytes(); }
        catch (IOException exception) { throw DomainException.badRequest("RESUME_INVALID", "Could not read the uploaded file."); }

        String storedName = UUID.randomUUID() + extension;
        String storedPath = storage.save("resumes", storedName, bytes);
        Resume resume = new Resume(user, originalName, storedPath, file.getContentType(), bytes.length);
        try {
            resume.markExtracted(extractor.extract(originalName, bytes));
        } catch (DomainException exception) {
            resume.markExtractionFailed(exception.getMessage());
        }
        return toResponse(resumes.save(resume));
    }

    @Transactional(readOnly = true)
    public ResumeDtos.ResumeResponse get(String id, AppUser user) {
        return toResponse(findOwned(id, user));
    }

    @Transactional
    public void delete(String id, AppUser user) {
        Resume resume = findOwned(id, user);
        List<InterviewSession> linkedSessions = sessions.findAllByResume_IdAndUser_Id(id, user.getId());
        linkedSessions.forEach(InterviewSession::unlinkResume);
        storage.delete(resume.getStoredFileName());
        resumes.delete(resume);
    }

    @Transactional(readOnly = true)
    public Resume findOwned(String id, AppUser user) {
        return resumes.findByIdAndUser_Id(id, user.getId())
                .orElseThrow(() -> DomainException.notFound("RESUME_NOT_FOUND", "Resume not found."));
    }

    private ResumeDtos.ResumeResponse toResponse(Resume resume) {
        return new ResumeDtos.ResumeResponse(resume.getId(), resume.getFileName(), resume.getSizeBytes(),
                resume.getUploadedAt(), resume.getExtractionStatus().name(), resume.getExtractedText());
    }

    private ResumeDtos.ResumeListItem listItem(Resume resume) {
        return new ResumeDtos.ResumeListItem(resume.getId(), resume.getFileName(), resume.getSizeBytes(),
                resume.getUploadedAt(), resume.getExtractionStatus().name());
    }
}
