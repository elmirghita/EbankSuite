package org.example.ebankbot.telegram;

import org.example.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.DefaultLongPollingUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

@Component
public class TelegramBot extends DefaultLongPollingUpdateConsumer implements SpringLongPollingBot {

    private final String telegramBotToken;
    private final CreditMcpClient creditClient;
    private final DepotConversation depots = new DepotConversation();
    private final TelegramClient telegramClient;
    private final TelegramLinkService linkService;
    private final EbankAIAgent aiAgent;

    public TelegramBot(@Value("${telegram.token}") String telegramBotToken, CreditMcpClient creditClient,
                        TelegramLinkService linkService,
                        EbankAIAgent aiAgent) {
        this.linkService = linkService;
        this.telegramBotToken = telegramBotToken;
        this.creditClient = creditClient;
        this.aiAgent = aiAgent;
        this.telegramClient = new OkHttpTelegramClient(telegramBotToken);
    }

    @Override
    public void consume(Update telegramRequest) {
        try {
            if (!telegramRequest.hasMessage()) return;
            String messageText = telegramRequest.getMessage().getText();
            String chatId = String.valueOf(telegramRequest.getMessage().getChatId());
            // La liaison se fait uniquement en conversation privée
            if (!telegramRequest.getMessage().isUserMessage()) return;
            if (messageText == null) return;
            if (traiterLiaison(chatId, messageText)) return;

            // Le dépôt ne passe pas par l'IA : l'identité vient uniquement de la liaison
            var client = linkService.clientDe(chatId).orElseThrow();
            if (messageText.trim().equalsIgnoreCase("/suivi")) {
                sendTextMessage(chatId, suivi(client));
                return;
            }
            String reponse = depots.repondre(chatId, messageText,
                    (montant, duree) -> creditClient.deposer(client, montant, duree));
            if (reponse == null) {
                // Aucun dépôt en cours : question libre, traitée par l'agent IA
                reponse = aiAgent.chat(new Prompt(messageText), chatId, client.email());
            }
            sendTextMessage(chatId, reponse);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String suivi(TelegramLinkService.Client client) {
        try {
            return creditClient.consulter(client);
        } catch (Exception e) {
            e.printStackTrace();
            return "Le service des crédits est momentanément indisponible. Réessayez dans quelques instants.";
        }
    }

    /** Renvoie true si le message est traité ici et ne doit pas aller à l'IA. */
    private boolean traiterLiaison(String chatId, String texte) throws TelegramApiException {
        String[] mots = texte == null ? new String[]{""} : texte.trim().split("\\s+");
        if (mots[0].equals("/link")) {
            depots.oublier(chatId);
            aiAgent.oublier(chatId); // nouveau compte lié : on repart d'une mémoire vide
            String reponse = mots.length != 2 ? "Utilisation : /link CODE"
                    : linkService.lier(chatId, mots[1])
                    .map(c -> "Compte lié : " + c.nom())
                    .orElse("Code invalide ou expiré. Générez-en un nouveau sur le site.");
            sendTextMessage(chatId, reponse);
            return true;
        }
        if (mots[0].equals("/unlink")) {
            linkService.delier(chatId);
            depots.oublier(chatId);
            aiAgent.oublier(chatId);
            sendTextMessage(chatId, "Compte délié.");
            return true;
        }
        if (linkService.clientDe(chatId).isEmpty()) {
            sendTextMessage(chatId, "Liez d'abord votre compte : connectez-vous au site, "
                    + "ouvrez « Lier Telegram », puis envoyez ici /link CODE.");
            return true;
        }
        return false;
    }

    private void sendTextMessage(String chatId, String text) throws TelegramApiException {
        telegramClient.execute(SendMessage.builder()
                .chatId(chatId)
                .text(text)
                .build());
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return this;
    }
}
