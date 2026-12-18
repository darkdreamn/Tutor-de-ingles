package com.tutordeingles.backend.dto;

public record TutorMessageRequest(
        String message,
        String level,
        String focus,
        String conversationId,
        String lastTutorMessage
) {}
