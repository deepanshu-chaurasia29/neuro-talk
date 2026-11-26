package com.neurotalk.backend.resume;

import com.neurotalk.backend.user.AppUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.List;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {
    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) { this.resumeService = resumeService; }

    @GetMapping
    public List<ResumeDtos.ResumeListItem> list(@AuthenticationPrincipal AppUser user) {
        return resumeService.list(user);
    }

    @PostMapping(consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public ResumeDtos.ResumeResponse upload(@AuthenticationPrincipal AppUser user,
                                            @RequestPart("file") MultipartFile file) {
        return resumeService.upload(user, file);
    }

    @GetMapping("/{id}")
    public ResumeDtos.ResumeResponse get(@PathVariable String id, @AuthenticationPrincipal AppUser user) {
        return resumeService.get(id, user);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, @AuthenticationPrincipal AppUser user) {
        resumeService.delete(id, user);
    }
}
