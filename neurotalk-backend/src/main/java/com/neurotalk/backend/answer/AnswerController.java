package com.neurotalk.backend.answer;

import com.neurotalk.backend.user.AppUser;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class AnswerController {
    private final AnswerService answerService;

    public AnswerController(AnswerService answerService) { this.answerService = answerService; }

    @PostMapping(value = "/sessions/{sessionId}/answers", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AnswerDtos.AnswerResponse submit(@PathVariable String sessionId,
                                            @RequestParam("questionId") String questionId,
                                            @RequestPart(value = "audio", required = false) MultipartFile audio,
                                            @RequestParam(value = "text", required = false) String text,
                                            @AuthenticationPrincipal AppUser user) {
        return answerService.submit(sessionId, questionId, audio, text, user);
    }

    @GetMapping("/answers/{id}")
    public AnswerDtos.AnswerResponse get(@PathVariable String id, @AuthenticationPrincipal AppUser user) {
        return answerService.get(id, user);
    }

    @GetMapping("/answers/{id}/audio")
    public ResponseEntity<byte[]> audio(@PathVariable String id, @AuthenticationPrincipal AppUser user) {
        AnswerService.AudioFile audio = answerService.getAudio(id, user);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(audio.contentType()));
        headers.setContentDisposition(ContentDisposition.inline().filename("answer-audio").build());
        headers.setCacheControl(CacheControl.noStore());
        return ResponseEntity.ok().headers(headers).body(audio.bytes());
    }
}
