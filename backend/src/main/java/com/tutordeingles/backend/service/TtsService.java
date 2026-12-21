package com.tutordeingles.backend.service;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class TtsService {
    private final RestClient restClient;

    public TtsService() {
        this.restClient = RestClient.builder()
                .baseUrl("http://127.0.0.1:8880")
                .build();
    }

    public byte[] synthesizeEnglishReply(String fullMessage, String voice, Double speed) {
        String englishText = extractEnglishDialogue(fullMessage);
        if (englishText.isBlank()) {
            return new byte[0];
        }
        return restClient.post()
                .uri("/v1/audio/speech")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "model", "kokoro",
                        "input", englishText,
                        "voice", (voice == null || voice.isBlank()) ? "af_heart" : voice,
                        "speed", (speed == null) ? 1.0: speed,
                        "response_format", "wav"
                ))
                .retrieve()
                .body(byte[].class);
    }

    private String extractEnglishDialogue(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        String afterDivider = text;
        if (text.contains("---")) {
            String[] parts = text.split("---");
            afterDivider = parts[parts.length - 1];
        }

        String[] lines = afterDivider.split("\\R");
        StringBuilder clean = new StringBuilder();

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("**Dica de gramática:**")
                || trimmed.startsWith("**Prática:**")
                || trimmed.startsWith("**Correção:**")
                || trimmed.startsWith("**Por quê:**")) {
                continue;
            }
            if (!trimmed.isEmpty()) {
                clean.append(trimmed).append(" ");
            }
        }
        return clean.toString()
                .replaceAll("\\*\\*|\\*|`|#", "")
                .replaceAll("[\\p{So}\\p{Cn}]", "")
                .replaceAll("\\s{2,}", " ")
                .trim();
    }

}
