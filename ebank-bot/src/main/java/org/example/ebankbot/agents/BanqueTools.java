package org.example.ebankbot.agents;

import org.example.ebankbot.mcp.McpServiceClient;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Seuls outils donnés à l'IA. Ils n'ont AUCUN paramètre d'identité : l'email du client
 * est placé dans le ToolContext par le code (liaison Telegram ou JWT), jamais par le LLM.
 */
@Component
public class BanqueTools {

    public static final String EMAIL = "email";

    private static final String NON_LIE =
            "Aucun compte E-Bank n'est associé à cette conversation. Liez votre compte depuis le site.";
    private static final String INCONNU = "Aucun client E-Bank n'est associé à ce compte.";
    private static final String INDISPONIBLE =
            "Le service bancaire est momentanément indisponible. Réessayez dans quelques instants.";
    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");

    private final McpServiceClient mcp;
    private final String customerUrl;
    private final String ebankUrl;

    public BanqueTools(McpServiceClient mcp,
                        @Value("${customer.url}") String customerUrl,
                        @Value("${ebank.url}") String ebankUrl) {
        this.mcp = mcp;
        this.customerUrl = customerUrl;
        this.ebankUrl = ebankUrl;
    }

    @Tool(description = "Fiche du client connecté (nom et email). Aucun paramètre : "
            + "l'identité du client est fournie par l'application.")
    public String maFiche(ToolContext toolContext) {
        String email = emailDe(toolContext);
        if (email == null) return NON_LIE;
        try {
            return mcp.appeler(customerUrl, "clientParEmail", Map.of("email", email));
        } catch (IllegalStateException e) {
            return INCONNU;
        } catch (Exception e) {
            e.printStackTrace();
            return INDISPONIBLE;
        }
    }

    @Tool(description = "Comptes bancaires du client connecté (identifiant, type, solde, date de création). "
            + "Aucun paramètre : l'identité du client est fournie par l'application.")
    public String mesComptes(ToolContext toolContext) {
        String email = emailDe(toolContext);
        if (email == null) return NON_LIE;
        try {
            String fiche = mcp.appeler(customerUrl, "clientParEmail", Map.of("email", email));
            Matcher m = ID.matcher(fiche);
            if (!m.find()) return INCONNU;
            Long customerId = Long.parseLong(m.group(1));
            return mcp.appeler(ebankUrl, "comptesDuClient", Map.of("customerId", customerId));
        } catch (IllegalStateException e) {
            return INCONNU;
        } catch (Exception e) {
            e.printStackTrace();
            return INDISPONIBLE;
        }
    }
    private String emailDe(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) return null;
        Object email = toolContext.getContext().get(EMAIL);
        return email instanceof String s && !s.isBlank() ? s : null;
    }
}
