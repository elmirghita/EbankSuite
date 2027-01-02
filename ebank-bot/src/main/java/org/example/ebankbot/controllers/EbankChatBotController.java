package org.example.ebankbot.controllers;

import org.example.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
public class EbankChatBotController {
    private final EbankAIAgent ebankAIAgent;

    public EbankChatBotController(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    /** Conversation et identité viennent du jeton : chaque utilisateur a sa mémoire et ne voit que ses données. */
    @GetMapping(value = "/chat", produces = MediaType.TEXT_PLAIN_VALUE)
    public String chat(@RequestParam String query, @AuthenticationPrincipal Jwt jwt) {
        return ebankAIAgent.chat(new Prompt(query), "web-" + jwt.getSubject(), jwt.getClaimAsString("email"));
    }

    @GetMapping(value = "/chatStream", produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> chatStream(@RequestParam String query, @AuthenticationPrincipal Jwt jwt) {
        return ebankAIAgent.chatStream(new Prompt(query), "web-" + jwt.getSubject(), jwt.getClaimAsString("email"));
    }
}
