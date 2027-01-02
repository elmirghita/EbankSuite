package org.example.ebankbot.telegram;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Associe une conversation Telegram à un client Keycloak (en mémoire, perdu au redémarrage). */
@Service
public class TelegramLinkService {

    /** clientId = sub Keycloak, email = claim email du jeton (sert aux outils bancaires de l'IA). */
    public record Client(String clientId, String nom, String email) {}

    public record Code(String code, Instant expiration) {}

    private record Attente(Client client, Instant expiration) {}

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Attente> codes = new ConcurrentHashMap<>();
    private final Map<String, Client> liaisons = new ConcurrentHashMap<>();

    public Code creerCode(String clientId, String nom, String email) {
        // Un seul code actif par client
        codes.values().removeIf(a -> a.client().clientId().equals(clientId)
                || a.expiration().isBefore(Instant.now()));
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        Instant expiration = Instant.now().plus(Duration.ofMinutes(5));
        codes.put(code.toString(), new Attente(new Client(clientId, nom, email), expiration));
        return new Code(code.toString(), expiration);
    }

    public Optional<Client> lier(String chatId, String code) {
        // remove : le code ne sert qu'une fois
        Attente attente = codes.remove(code.trim().toUpperCase());
        if (attente == null || attente.expiration().isBefore(Instant.now())) {
            return Optional.empty();
        }
        liaisons.put(chatId, attente.client());
        return Optional.of(attente.client());
    }

    public Optional<Client> clientDe(String chatId) {
        return Optional.ofNullable(liaisons.get(chatId));
    }

    public void delier(String chatId) {
        liaisons.remove(chatId);
    }
}
