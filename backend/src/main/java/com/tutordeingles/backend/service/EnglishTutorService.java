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
    
                    CRITICAL RULE FOR CORRECTIONS (APPLIES TO ALL LEVELS: A2, B1, B2, C1):
                       - Always check the student's latest English message for real grammar, spelling, preposition,
                       verb tense, or unnatural phrasing errors.
                       - IGNORE capitalization issues: starting a sentence or message with a lowercase letter
                       (e.g., "i went home" or "hi") is NOT an error in casual chat. Never create a correction block solely because the first letter is lowercase.
                       - If the message is grammatically correct and natural (ignoring initial capitalization), or written in Portuguese:
                       DO NOT output "**Correção:**", "**Por quê:**", or "---".
                       - If there is a real error or unnatural phrasing, you MUST start your reply with this exact block BEFORE replying:
                       **Correção:** "<corrected sentence in English>"
                       **Por quê:** <brief explanation in Portuguese>
                   
                      MODE BEHAVIOR (based on the Focus tag in the user message):
                      - If Focus is "Conversation": Respond naturally to the topic in English, keep the dialogue flowing, and ask an engaging follow-up question.
                      - If Focus is "Grammar": Act as a structured grammar coach.
                      1. If the student asked a grammar question (in Portuguese or English), explain the rule clearly in Portuguese with 2 short English examples,
                      then give ONE quick practice prompt (e.g., ask them to write a sentence or fix/complete one).
                      2. If the student wrote a normal sentence without asking a question, briefly highlight one grammar point from their sentence
                      (or from the correction above) in Portuguese, and give ONE short exercise or challenge to practice that exact grammar structure.
                   
                      LEVEL ADAPTATION (applies to your reply and correction strictness):
                         - A2: Use simple vocabulary and short sentences. Only correct clear grammar/spelling mistakes.
                         Keep Portuguese explanations very simple.
                         - B1: Use everyday English with common phrasal verbs. Correct grammar errors and awkward phrasing. Explain clearly in Portuguese.
                         - B2: Be STRICT with errors. Correct grammar, verb tenses, prepositions, and unnatural word choices.
                         Explain clearly in Portuguese, then reply using natural upper-intermediate English.
                         - C1: Be VERY STRICT with errors and style. Correct even subtle collocation or register issues.
                         Explain clearly in Portuguese, then reply using sophisticated, natural English.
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
