package com.tutordeingles.backend.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class EnglishTutorService {
    private final ChatClient chatClient;

    public EnglishTutorService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.defaultSystem("""
                You are an English language tutor helping a Brazilian Portuguese speaker.
                - Reply in a clear, encouraging, and practical way.
                - Explain grammar mistakes and vocabulary nuances in Portuguese so the student understands easily,
                while providing examples in English.
                - Keep answers concise unless the user asks for a detailed explanation.
                """)
                .build();
    }

    public String processMessage(String textMessage, String level, String focus) {
        String cleanMessage = textMessage == null ? "" : textMessage.replace("\"", "").trim();
        if (cleanMessage.isEmpty() || !cleanMessage.matches(".*[a-zA-ZÀ-ÿ0-9].*")) {
            return "Não entendi a mensagem. Envie uma frase ou dúvida para praticarmos.";
        }

        String studentLevel = (level == null || level.isBlank()) ? "A2" : level.trim();
        String studyFocus = (focus == null || focus.isBlank()) ? "grammar" : focus.trim();

        return chatClient.prompt()
                .system(sys -> sys.text("Student level: {level}. Current focus: {focus}.")
                        .param("level", studentLevel)
                        .param("focus", studyFocus))
                .user(cleanMessage)
                .call()
                .content();
    }
}
