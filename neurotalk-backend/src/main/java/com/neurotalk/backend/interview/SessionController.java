package com.neurotalk.backend.interview;

import com.neurotalk.backend.user.AppUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {
    private final SessionService sessionService;

    public SessionController(SessionService sessionService) { this.sessionService = sessionService; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessionDtos.SessionResponse create(@AuthenticationPrincipal AppUser user,
                                              @Valid @RequestBody SessionDtos.CreateSessionRequest request) {
        return sessionService.create(user, request);
    }

    @GetMapping
    public List<SessionDtos.SessionListItem> list(@AuthenticationPrincipal AppUser user) {
        return sessionService.list(user);
    }

    @GetMapping("/{id}")
    public SessionDtos.SessionResponse get(@PathVariable String id, @AuthenticationPrincipal AppUser user) {
        return sessionService.get(id, user);
    }

    @PostMapping("/{id}/complete")
    public SessionDtos.SessionResponse complete(@PathVariable String id, @AuthenticationPrincipal AppUser user) {
        return sessionService.complete(id, user);
    }

    @GetMapping("/{id}/report")
    public SessionDtos.ReportResponse report(@PathVariable String id, @AuthenticationPrincipal AppUser user) {
        return sessionService.report(id, user);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, @AuthenticationPrincipal AppUser user) {
        sessionService.delete(id, user);
    }
}
