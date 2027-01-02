package org.example.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Map;

@Service
public class EbankAIAgent {
    private final ChatClient chatClient;
    private final ChatMemory chatMemory;

    public EbankAIAgent(ChatClient.Builder chatClient, ChatMemory chatMemory, BanqueTools banqueTools) {
        this.chatMemory = chatMemory;
        this.chatClient = chatClient
                .defaultSystem("""
                        Vous êtes l'assistant E-Bank du client connecté.
                        Pour ses données, utilisez uniquement les outils maFiche et mesComptes :
                        ils renvoient les informations de ce client seulement.
                        Vous n'avez accès à aucun autre client et vous ne pouvez rien créer ni modifier.
                        Si on vous demande les données d'un autre client ou de toute la banque, refusez poliment.
                        Pour une demande de crédit, indiquez la commande /credit ; pour suivre ses demandes, /suivi.
                        Si l'information n'est pas disponible, répondez JE NE SAIS PAS.
                        """)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(banqueTools)
                .build();
    }

    /** email : identité du client, fournie par le code appelant (liaison Telegram ou JWT), jamais par le LLM. */
    public String chat(Prompt prompt, String conversationId, String email) {
        return chatClient.prompt(prompt)
                .toolContext(contexte(email))
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    public Flux<String> chatStream(Prompt prompt, String conversationId, String email) {
        return chatClient.prompt(prompt)
                .toolContext(contexte(email))
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();
    }

    /** Efface la mémoire d'une conversation (changement de compte lié). */
    public void oublier(String conversationId) {
        chatMemory.clear(conversationId);
    }

    private Map<String, Object> contexte(String email) {
        return Map.of(BanqueTools.EMAIL, email == null ? "" : email);
    }
}
