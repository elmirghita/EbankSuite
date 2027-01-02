package org.example.creditservice.mcp;

import lombok.RequiredArgsConstructor;
import org.example.creditservice.entities.Canal;
import org.example.creditservice.entities.Statut;
import org.example.creditservice.service.DemandeService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.stream.Collectors;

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

    @McpTool(name = "consulterDemandes", description = "Liste les demandes de crédit du client lié")
    public String consulter(@McpToolParam(description = "sub Keycloak du client lié") String clientId) {
        var demandes = service.duClient(clientId);
        if (demandes.isEmpty()) return "Vous n'avez aucune demande de crédit.";
        // Les 10 plus récentes, pour rester sous la limite d'un message Telegram
        return demandes.stream().limit(10)
                .map(d -> d.getReference() + " : " + d.getMontant().toPlainString() + " sur "
                        + d.getDureeMois() + " mois, " + libelle(d.getStatut())
                        + (d.getMotif() == null ? "" : " (motif : " + d.getMotif() + ")"))
                .collect(Collectors.joining("\n"));
    }

    private String libelle(Statut statut) {
        return switch (statut) {
            case EN_ATTENTE -> "en attente";
            case ACCEPTEE -> "acceptée";
            case REFUSEE -> "refusée";
        };
    }
}
