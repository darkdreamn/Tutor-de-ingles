package com.tutordeingles.backend.controller;

import com.tutordeingles.backend.dto.TutorMessageRequest;
import com.tutordeingles.backend.dto.TutorMessageResponse;
import com.tutordeingles.backend.service.EnglishTutorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tutor")
public class EnglishTutorController {
    private final EnglishTutorService service;

    public EnglishTutorController(EnglishTutorService service) {
        this.service = service;
    }

    @PostMapping("/message")
    public ResponseEntity<TutorMessageResponse> sendMessage(@RequestBody TutorMessageRequest request) {
        String reply = service.processMessage(
                request.message(),
                request.level(),
                request.focus(),
                request.conversationId(),
                request.lastTutorMessage()
        );
        return ResponseEntity.ok(new TutorMessageResponse(reply));
    }
}
