package org.example.ebankbot.telegram;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Dialogue de dépôt : montant, durée, récapitulatif, confirmation. Rien n'est envoyé avant « oui ». */
public class DepotConversation {

    public interface Depot {
        String deposer(BigDecimal montant, int dureeMois);
    }

    private record Brouillon(BigDecimal montant, Integer duree, Instant expiration) {}

    private final Map<String, Brouillon> brouillons = new ConcurrentHashMap<>();

    public void oublier(String chatId) {
        brouillons.remove(chatId);
    }

    public String repondre(String chatId, String texte, Depot depot) {
        String message = texte.trim().toLowerCase();
        Brouillon b = brouillons.get(chatId);
        if (b != null && b.expiration().isBefore(Instant.now())) {
            brouillons.remove(chatId);
            b = null;
        }
        if (message.equals("/credit")) {
            enregistrer(chatId, null, null);
            return "Quel montant souhaitez-vous ? (1000 à 1000000)";
        }
        if (b == null) {
            return "Envoyez /credit pour faire une demande de crédit, ou /suivi pour voir vos demandes.";
        }
        if (message.equals("non") || message.equals("/annuler")) {
            brouillons.remove(chatId);
            return "Demande annulée. Rien n'a été enregistré.";
        }
        if (b.montant() == null) {
            BigDecimal montant;
            try {
                montant = new BigDecimal(message.replace(" ", "").replace(",", "."));
            } catch (NumberFormatException e) {
                return "Saisissez un montant en chiffres, ou /annuler.";
            }
            if (montant.compareTo(BigDecimal.valueOf(1_000)) < 0 || montant.compareTo(BigDecimal.valueOf(1_000_000)) > 0) {
                return "Le montant doit être entre 1000 et 1000000.";
            }
            enregistrer(chatId, montant, null);
            return "Sur combien de mois ? (6 à 360)";
        }
        if (b.duree() == null) {
            int duree;
            try {
                duree = Integer.parseInt(message);
            } catch (NumberFormatException e) {
                return "Saisissez un nombre de mois, ou /annuler.";
            }
            if (duree < 6 || duree > 360) {
                return "La durée doit être entre 6 et 360 mois.";
            }
            enregistrer(chatId, b.montant(), duree);
            return "Récapitulatif : " + b.montant().toPlainString() + " sur " + duree
                    + " mois.\nConfirmez-vous ? (oui / non)";
        }
        if (!message.equals("oui")) {
            return "Répondez « oui » pour confirmer ou « non » pour annuler.";
        }
        brouillons.remove(chatId); // un seul dépôt par confirmation
        try {
            return "Demande enregistrée. Référence : " + depot.deposer(b.montant(), b.duree());
        } catch (Exception e) {
            e.printStackTrace();
            return "Le dépôt n'a pas pu être confirmé. Vérifiez « Crédits » sur le site avant de recommencer.";
        }
    }

    private void enregistrer(String chatId, BigDecimal montant, Integer duree) {
        brouillons.put(chatId, new Brouillon(montant, duree, Instant.now().plus(Duration.ofMinutes(10))));
    }
}
