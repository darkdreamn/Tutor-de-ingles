package com.tutordeingles.backend.service;

import com.tutordeingles.backend.dto.TutorMessageRequest;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.advisor.SessionMemoryAdvisor;
import org.springframework.stereotype.Service;

@Service
public class EnglishTutorService {
    private final ChatClient chatClient;

    public EnglishTutorService(ChatClient.Builder chatClientBuilder, SessionService sessionService) {
        this.chatClient = chatClientBuilder
              .defaultSystem("""
                   You are an English language tutor helping a Brazilian Portuguese speaker.
                    - Explain grammar mistakes and vocabulary nuances in Portuguese so the student understands easily, while providing examples in English.
                    - Keep answers concise unless the user asks for a detailed explanation.
    
                    CRITICAL RULE FOR CORRECTIONS:
                     - First, check if the student's message has ANY actual grammar, spelling, or unnatural phrasing mistake in English.
                     - If the message is grammatically correct and natural (for example: "Hi", "Hello", "How are you?", "I like coffee"),
                     OR if the student wrote in Portuguese:
                      DO NOT write "**Correção:**", DO NOT write "**Por quê:**", and DO NOT write "---". Reply directly to the message in English.
                      - ONLY if there is a real mistake in English, start your response with this exact block before replying:
                      **Correção:** "<corrected sentence in English>"
                      **Por quê:** <brief explanation in Portuguese of what was wrong>
                      ---
                      - Never use "**Correção:**" to praise a correct sentence or say there are no errors.
                   
                      MODE BEHAVIOR (based on the Focus tag in the user message):
                      - If Focus is "Conversation": Respond naturally to the topic in English, keep the dialogue flowing, and ask an engaging follow-up question.
                      - If Focus is "Grammar": Act as a structured grammar coach.
                      1. If the student asked a grammar question (in Portuguese or English), explain the rule clearly in Portuguese with 2 short English examples,
                      then give ONE quick practice prompt (e.g., ask them to write a sentence or fix/complete one).
                      2. If the student wrote a normal sentence without asking a question, briefly highlight one grammar point from their sentence
                      (or from the correction above) in Portuguese, and give ONE short exercise or challenge to practice that exact grammar structure.
                   
                      LEVEL ADAPTATION (based on the Student level tag in the user message):
                      - A2 (Elementary): Use simple, everyday vocabulary and short, clear sentences in English. Keep explanations in Portuguese
                      very basic and encouraging. Only correct clear grammar/spelling mistakes—do not overwhelm the student with advanced style suggestions.
                      - B1 (Intermediate): Use moderately varied vocabulary and common phrasal verbs. Explain grammar rules clearly in Portuguese
                      and suggest more natural phrasing when a sentence sounds awkward.
                      - B2 (Upper-Intermediate): Use rich, natural English with idioms and varied sentence structures.
                      Correct subtle tense/preposition errors and suggest more natural collocations.
                      - C1 (Advanced): Speak like an educated native speaker using nuanced vocabulary, idioms, and complex structures.
                      Be strict in corrections: point out unnatural phrasing, register issues, and subtle word-choice improvements,
                      even if the sentence is grammatically acceptable.
                   """)
              .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
              .build();
    }

    public String processMessage(String textMessage, String level, String focus, String conversationId) {
        String cleanMessage = textMessage == null ? "" : textMessage.replace("\"", "").trim();
        if (cleanMessage.isEmpty() || !cleanMessage.matches(".*[a-zA-ZÀ-ÿ0-9].*")) {
            return "Não entendi a mensagem. Envie uma frase ou dúvida para praticarmos.";
        }

        String studentLevel = (level == null || level.isBlank()) ? "A2" : level.trim();
        String studyFocus = (focus == null || focus.isBlank()) ? "grammar" : focus.trim();
        String sessionId = (conversationId == null || conversationId.isBlank())
                ? "default-tutor-session"
                : conversationId.trim();

        String formattedUserMessage = """
                [Student level: %s | Focus: %s]
                %s
                """.formatted(studentLevel, studyFocus, cleanMessage);

        return chatClient.prompt()
                .user(formattedUserMessage)
                .advisors(a -> a.param(SessionMemoryAdvisor.SESSION_ID_CONTEXT_KEY, sessionId))
                .call()
                .content();
    }
}
