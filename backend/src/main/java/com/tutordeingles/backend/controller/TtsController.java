package com.tutordeingles.backend.controller;

import com.tutordeingles.backend.dto.TtsRequest;
import com.tutordeingles.backend.service.TtsService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tutor")
public class TtsController {
    private final TtsService ttsService;

    public TtsController(TtsService ttsService) {
        this.ttsService = ttsService;
    }

    @PostMapping(value = "/tts", produces = "audio/mpeg")
    public ResponseEntity<byte[]> speak(@RequestBody TtsRequest request) {
        byte[] audio = ttsService.synthesizeEnglishReply(
                request.text(),
                request.voice(),
                request.speed()
        );

        if (audio == null || audio.length == 0) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("audio/mpeg"))
            .body(audio);
    }
}
