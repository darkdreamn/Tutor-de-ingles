package com.tutordeingles.backend.dto;

public record TtsRequest(
        String text,
        String voice,
        Double speed
) {}
