package com.neurotalk.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class NeuroTalkApplication {
    public static void main(String[] args) {
        SpringApplication.run(NeuroTalkApplication.class, args);
    }
}
