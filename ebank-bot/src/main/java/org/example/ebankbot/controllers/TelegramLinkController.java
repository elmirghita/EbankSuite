package org.example.ebankbot.controllers;

import org.example.ebankbot.telegram.TelegramLinkService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/telegram")
public class TelegramLinkController {

    private final TelegramLinkService service;

    public TelegramLinkController(TelegramLinkService service) {
        this.service = service;
    }

    // L'identité vient toujours du jeton, jamais de la requête
    @PostMapping("/link-code")
    public TelegramLinkService.Code creerCode(@AuthenticationPrincipal Jwt jwt) {
        return service.creerCode(jwt.getSubject(), jwt.getClaimAsString("name"), jwt.getClaimAsString("email"));
    }
}
