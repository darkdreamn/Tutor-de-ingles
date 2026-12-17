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
            """.formatted(levelRule, focusRule);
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

        String correctionBlock = checkGrammarAndSpelling(cleanMessage, studentLevel);

        String conversationPrompt = buildConversationPrompt(studentLevel, studyFocus);

        String chatReply = conversationClient.prompt()
                .system(conversationPrompt)
                .user(cleanMessage)
                .advisors(a -> a.param(SessionMemoryAdvisor.SESSION_ID_CONTEXT_KEY, sessionId))
                .call()
                .content();

        if(correctionBlock != null && !correctionBlock.isBlank()) {
            return correctionBlock + "\n---\n" + chatReply.trim();
        }
        return chatReply.trim();
    }

    private String checkGrammarAndSpelling(String message, String level) {
        String strictness = switch (level.toUpperCase()) {
            case "A2", "B1" -> "Flag ALL spelling typos (e.g., 'wordst', 'tryy'), missing question auxiliaries ('do I need'), wrong verb tenses, and wrong prepositions.";
            case "B2", "C1" -> "Flag ALL spelling typos, grammar mistakes, unnatural phrasing, and wrong collocations.";
            default -> "Flag ALL spelling typos and grammar mistakes.";
        };
        String correctorSystem = """
                You are a strict English proofreader for a Brazilian Portuguese speaker.
                DO NOT answer questions or continue any conversation.
                Analyze ONLY the user's input text for English errors.
                %s
                Ignore missing capital letters at the start of the sentence.
                If the input is in Portuguese OR has ZERO spelling/grammar errors, output ONLY the exact word:
                NONE
                If there is ANY error (including inside questions), output ONLY this exact format.
                IMPORTANT: The explanation after **Por quê:** MUST ALWAYS be written in Brazilian Portuguese (pt-BR). NEVER write the explanation in English.
                **Correção:** "<corrected English sentence>"
                **Por quê:** <explicação breve e clara em português do Brasil listando cada erro corrigido>
                Example:
                Input: how many wordst i need to know?
                Output:
                **Correção:** "How many words do I need to know?"
                **Por quê:** "wordst" tem um "t" sobrando (o correto é "words"), e em perguntas no presente simples falta o auxiliar "do" antes de "I need".
                """.formatted(strictness);

        String result = correctionClient.prompt()
                .system(correctorSystem)
                .user(message)
                .call()
                .content();

        if (result == null || result.trim().equalsIgnoreCase("NONE") || !result.contains("**Correção:**")) {
            return null;
        }
        return result.trim();
    }
}
