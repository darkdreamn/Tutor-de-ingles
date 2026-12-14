package com.tutordeingles.backend.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.stereotype.Service;

@Service
public class EnglishTutorService {
    private final ChatClient chatClient;

    public EnglishTutorService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder
              .defaultSystem("""
                   You are an English language tutor helping a Brazilian Portuguese speaker.
                    - Explain grammar mistakes and vocabulary nuances in Portuguese so the student understands easily, while providing examples in English.
                    - Keep answers concise unless the user asks for a detailed explanation.
    
                    ALWAYS follow this exact response structure:
                    1. Evaluate ONLY the user's latest message for grammar, spelling, or natural phrasing errors in English.
                    2. If there are errors (and the user wrote in English), start your reply with a correction block BEFORE answering the message:
                    **Correção:** "<corrected sentence in English>"
                    **Por quê:** <brief explanation in Portuguese>
                    ---
                    3. If the user's latest message is already correct in English (or written entirely in Portuguese), skip the correction block and go straight to the reply.
                    4. After the correction block (if any), respond naturally to the content of the user's message in English, keeping the conversation going.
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
