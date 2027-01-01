package org.example.ebankbot.telegram;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;

/** Client MCP du Credit-Service. Volontairement non exposé à l'IA. */
@Component
public class CreditMcpClient {

    private final String issuer;
    private final String secret;
    private final String creditUrl;

    public CreditMcpClient(@Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer,
                           @Value("${bot.client-secret}") String secret,
                           @Value("${credit.url}") String creditUrl) {
        this.issuer = issuer;
        this.secret = secret;
        this.creditUrl = creditUrl;
    }

    public String deposer(TelegramLinkService.Client client, BigDecimal montant, int dureeMois) {
        return appeler("deposerDemandeCredit", Map.of(
                "clientId", client.clientId(),
                "clientNom", client.nom(),
                "montant", montant,
                "dureeMois", dureeMois)).replace("\"", "");
    }

    public String consulter(TelegramLinkService.Client client) {
        return appeler("consulterDemandes", Map.of("clientId", client.clientId()));
    }

    private String appeler(String outil, Map<String, Object> arguments) {
        String token = jeton();
        var transport = HttpClientStreamableHttpTransport.builder(creditUrl)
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
                throw new IllegalStateException("Appel MCP refusé : " + resultat.content());
            }
            return ((McpSchema.TextContent) resultat.content().get(0)).text();
        }
    }

    // Jeton du compte de service ebank-bot (rôle SERVICE_CHATBOT)
    private String jeton() {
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
        return (String) reponse.get("access_token");
    }
}
