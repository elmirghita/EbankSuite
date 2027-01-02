package org.example.ebankbot.mcp;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Map;

/**
 * Appels MCP vers les microservices (credit, customer, ebank) avec le jeton du compte de service
 * ebank-bot (rôle SERVICE_CHATBOT). Utilisé par le code du bot, jamais exposé directement à l'IA.
 */
@Component
public class McpServiceClient {

    private final String issuer;
    private final String secret;

    private String jeton;
    private Instant expiration = Instant.EPOCH;

    public McpServiceClient(@Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer,
                            @Value("${bot.client-secret}") String secret) {
        this.issuer = issuer;
        this.secret = secret;
    }

    /** Appelle l'outil MCP `outil` du service situé à `baseUrl` et renvoie sa réponse texte (JSON). */
    public String appeler(String baseUrl, String outil, Map<String, Object> arguments) {
        String token = jeton();
        var transport = HttpClientStreamableHttpTransport.builder(baseUrl)
                .endpoint("/mcp")
                .httpRequestCustomizer((builder, method, uri, body, context) ->
                        builder.header("Authorization", "Bearer " + token))
                .build();
        try (var mcp = McpClient.sync(transport).build()) {
            mcp.initialize();
            var resultat = mcp.callTool(McpSchema.CallToolRequest.builder(outil)
                    .arguments(arguments)
                    .build());
            if (Boolean.TRUE.equals(resultat.isError())) {
                throw new IllegalStateException("Appel MCP refusé (" + outil + ") : " + resultat.content());
            }
            return ((McpSchema.TextContent) resultat.content().get(0)).text();
        }
    }

    /** Jeton client credentials, gardé en cache jusqu'à 30 s avant son expiration. */
    private synchronized String jeton() {
        if (jeton != null && Instant.now().isBefore(expiration)) {
            return jeton;
        }
        var formulaire = new LinkedMultiValueMap<String, String>();
        formulaire.add("grant_type", "client_credentials");
        formulaire.add("client_id", "ebank-bot");
        formulaire.add("client_secret", secret);
        Map<?, ?> reponse = RestClient.create().post()
                .uri(issuer + "/protocol/openid-connect/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(formulaire)
                .retrieve()
                .body(Map.class);
        jeton = (String) reponse.get("access_token");
        Object expiresIn = reponse.get("expires_in");
        long secondes = expiresIn instanceof Number n ? n.longValue() : 60;
        expiration = Instant.now().plusSeconds(Math.max(secondes - 30, 10));
        return jeton;
    }
}
