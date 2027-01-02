package org.example.creditservice.mcp;

import lombok.RequiredArgsConstructor;
import org.example.creditservice.entities.Canal;
import org.example.creditservice.service.DemandeService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class CreditMcpTools {

    private final DemandeService service;

    @McpTool(name = "deposerDemandeCredit", description = "Dépose une demande de crédit confirmée par le client")
    public String deposer(@McpToolParam(description = "sub Keycloak du client lié") String clientId,
                          @McpToolParam(description = "nom du client") String clientNom,
                          @McpToolParam(description = "montant") BigDecimal montant,
                          @McpToolParam(description = "durée en mois") int dureeMois) {
        return service.deposer(clientId, clientNom, montant, dureeMois, Canal.TELEGRAM).getReference();
    }
}
