package org.example.ebankbot.telegram;

import org.example.ebankbot.mcp.McpServiceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/** Client MCP du Credit-Service. Volontairement non exposé à l'IA. */
@Component
public class CreditMcpClient {

    private final McpServiceClient mcp;
    private final String creditUrl;

    public CreditMcpClient(McpServiceClient mcp, @Value("${credit.url}") String creditUrl) {
        this.mcp = mcp;
        this.creditUrl = creditUrl;
    }

    public String deposer(TelegramLinkService.Client client, BigDecimal montant, int dureeMois) {
        return mcp.appeler(creditUrl, "deposerDemandeCredit", Map.of(
                "clientId", client.clientId(),
                "clientNom", client.nom(),
                "montant", montant,
                "dureeMois", dureeMois)).replace("\"", "");
    }

    public String consulter(TelegramLinkService.Client client) {
        return mcp.appeler(creditUrl, "consulterDemandes", Map.of("clientId", client.clientId()));
    }
}
