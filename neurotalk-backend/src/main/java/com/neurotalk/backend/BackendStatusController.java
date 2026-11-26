package com.neurotalk.backend;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class BackendStatusController {
    @GetMapping("/")
    public Map<String, String> status() {
        return Map.of(
                "application", "NeuroTalk Backend",
                "status", "RUNNING",
                "message", "The API is running. Open the React frontend at http://localhost:5173.",
                "health", "/actuator/health"
        );
    }
}
