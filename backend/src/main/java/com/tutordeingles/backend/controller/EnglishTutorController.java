package com.tutordeingles.backend.controller;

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
    public ResponseEntity<String> sendMessage(@RequestBody String textMessage) {
        String responseIA = service.processMessage(textMessage);
        return ResponseEntity.ok(responseIA);
    }
}
