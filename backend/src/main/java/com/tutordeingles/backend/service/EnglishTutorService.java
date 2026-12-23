package com.tutordeingles.backend.service;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.advisor.SessionMemoryAdvisor;
import org.springframework.stereotype.Service;

@Service
public class EnglishTutorService {
    private final ChatClient conversationClient;
    private final ChatClient correctionClient;

    public EnglishTutorService(ChatClient.Builder chatClientBuilder, SessionService sessionService) {
        this.conversationClient = chatClientBuilder.clone()
                .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
                .build();

        this.correctionClient = chatClientBuilder.clone().build();
    }

    private String buildConversationPrompt(String level, String focus) {
        String levelRule = switch (level.toUpperCase()) {
            case "A2" -> "Student level: A2 (Elementary). Use simple vocabulary and short sentences. Only correct clear grammar/spelling mistakes.";
            case "B1" -> "Student level: B1 (Intermediate). Use everyday English with common phrasal verbs. Correct grammar errors and awkward phrasing.";
            case "B2" -> "Student level: B2 (Upper-Intermediate). Be strict with verb tenses, prepositions, and unnatural word choices. Reply using rich, natural English.";
            case "C1" -> "Student level: C1 (Advanced). Be very strict with style, collocations, and register. Reply using sophisticated, native-like English.";
            default   -> "Student level: B1 (Intermediate).";
        };

        String focusRule = "grammar".equalsIgnoreCase(focus)
                ? "Mode: Grammar practice (follow this exact structure in every level): " +
                "            1. Reply briefly to the student's message in English (1-2 sentences)." +
                "            2. **Dica de gramática:** Explain ONE grammar point related to the conversation in Brazilian Portuguese (pt-BR)." +
                "            3. **Prática:** Give ONE short exercise asking the student to build a sentence using specific words or a structure." +
                "            Example:" +
                "            That sounds like a busy week!" +
                "            **Dica de gramática:** No nível B1, usamos *phrasal verbs* como \"look forward to\" " +
                "            seguidos de verbo com *-ing* (ex: \"I look forward to seeing you\")." +
                "            **Prática:** Crie uma frase usando \"look forward to\" + algo que você quer fazer no fim de semana."
                : "Mode: Conversation. Reply naturally to the topic in English and ask a follow-up question.";

        return """
                You are a friendly English tutor for a Brazilian Portuguese speaker.
                %s
                %s
                DO NOT include any **Correção:** or **Por quê:** section in your response;
                focus only on replying naturally to the student's message or question.
                If the student asks you to explain a previous correction or grammar point from the conversation history,
                answer clearly in Brazilian Portuguese (pt-BR) based strictly on what was actually written in the chat,
                without inventing words that were not in the student's message.
            """.formatted(levelRule, focusRule);
    }

    public String processMessage(String textMessage, String level, String focus, String conversationId, String lastTutorMessage) {
        String cleanMessage = textMessage == null ? "" : textMessage.replace("\"", "").trim();
        if (cleanMessage.isEmpty() || !cleanMessage.matches(".*[a-zA-ZÀ-ÿ0-9].*")) {
            return "Não entendi a mensagem. Envie uma frase ou dúvida para praticarmos.";
        }

        String studentLevel = (level == null || level.isBlank()) ? "A2" : level.trim();
        String studyFocus = (focus == null || focus.isBlank()) ? "Conversation" : focus.trim();
        String sessionId = (conversationId == null || conversationId.isBlank())
                ? "default-tutor-session"
                : conversationId.trim();

        String correctionBlock = checkGrammarAndSpelling(cleanMessage, studentLevel, lastTutorMessage);

        String conversationPrompt = buildConversationPrompt(studentLevel, studyFocus);

        String chatReply = conversationClient.prompt()
                .system(conversationPrompt)
                .user(cleanMessage)
                .advisors(a -> a.param(SessionMemoryAdvisor.SESSION_ID_CONTEXT_KEY, sessionId))
                .call()
                .content();

        String safeChatReply = chatReply == null ? "" : chatReply.trim();

        if(correctionBlock != null && !correctionBlock.isBlank()) {
            return correctionBlock + "\n---\n" + safeChatReply;
        }
        return safeChatReply;
    }

    private String checkGrammarAndSpelling(String message, String level, String lastTutorMessage) {
        String explanationStyle = switch (level.toUpperCase()) {
            case "A2" -> "Use linguagem simples e direta em pt-BR, adequada para iniciante (A2).";
            case "B1" -> "Use linguagem clara e objetiva em pt-BR, adequada para nível intermediário (B1).";
            case "B2" -> "Use explicação clara em pt-BR para nível intermediário-superior (B2), comentando naturalidade quando fizer sentido.";
            case "C1" -> "Use explicação clara e precisa em pt-BR para nível avançado (C1), comentando naturalidade e colocação vocabular quando fizer sentido.";
            default   -> "Use linguagem clara e objetiva em pt-BR.";
        };
        String correctorSystem = """
            You are a strict English proofreader for a Brazilian Portuguese speaker.
            Analyze ONLY the user's input text for spelling typos (such as "einglish", "wordst", "tryy") and real grammar/structure mistakes, even in short or incomplete phrases.
            %s
            Ignore missing capital letters at the start of the sentence.

            CRITICAL RULES:
            1. If the input has NO spelling typos and NO real grammar/structure mistakes, or is written in Portuguese, output ONLY: NONE
            2. NEVER output a corrected sentence that is identical to the original text (ignoring case and punctuation).
            3. NEVER add conversational follow-ups, greetings, or questions.
            4. ALWAYS write the explanation after **Por quê:** in Brazilian Portuguese (pt-BR).
            5. The "Correction:" field must contain ONLY the corrected sentence in ENGLISH.

            Example:
            Input: training einglish
            Output:
            **Correção:** "I'm practicing English." (ou "Practicing English.")
            **Por quê:** A palavra "einglish" está com erro de grafia (o correto é "English"), e em inglês o mais natural para falar da ação é completar com sujeito e verbo, como "I'm practicing English" ou "I'm training in English".

            If there is a real error or typo, output ONLY:
            **Correção:** "<corrected English sentence>"
            **Por quê:** <explicação em pt-BR>
            """.formatted(explanationStyle);

        String sanitizedContext = (lastTutorMessage == null || lastTutorMessage.isBlank())
                ? "None"
                : lastTutorMessage.replace("\"", "").trim();

        String userInput = """
            Previous tutor message (context only): %s
            Student's message to proofread: %s
            """.formatted(sanitizedContext, message);

        String result = correctionClient.prompt()
                .system(correctorSystem)
                .user(userInput)
                .call()
                .content();

        if (result == null || result.trim().equalsIgnoreCase("NONE") || !result.contains("**Correção:**")) {
            return null;
        }

        String correctedLine = extractCorrectedSentence(result);
        if (correctedLine != null && normalize(correctedLine).equals(normalize(message))) {
            return null;
        }

        return result.trim();
    }

    private String extractCorrectedSentence(String result) {
        for (String line : result.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("**Correção:**")) {
                return trimmed
                        .replaceFirst("^\\*\\*Correção:\\*\\*", "")
                        .replace("\"", "")
                        .trim();
            }
        }
        return null;
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.toLowerCase()
                .replaceAll("[^a-z0-9]", "")
                .trim();
    }
}
