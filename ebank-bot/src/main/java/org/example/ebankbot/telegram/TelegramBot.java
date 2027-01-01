package org.example.ebankbot.telegram;

import org.example.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.DefaultLongPollingUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Component
public class TelegramBot extends DefaultLongPollingUpdateConsumer implements SpringLongPollingBot {

    private final String telegramBotToken;
    private final EbankAIAgent aiAgent;
    private final TelegramClient telegramClient;
    private final TelegramLinkService linkService;

    public TelegramBot(@Value("${telegram.token}") String telegramBotToken, EbankAIAgent aiAgent,
                       TelegramLinkService linkService) {
        this.linkService = linkService;
        this.telegramBotToken = telegramBotToken;
        this.aiAgent = aiAgent;
        this.telegramClient = new OkHttpTelegramClient(telegramBotToken);
    }

    // Équivalent de onUpdateReceived chez le prof
    @Override
    public void consume(Update telegramRequest) {
        try {
            if (!telegramRequest.hasMessage()) return;
            String messageText = telegramRequest.getMessage().getText();
            String chatId = String.valueOf(telegramRequest.getMessage().getChatId());
            // La liaison se fait uniquement en conversation privée
            if (!telegramRequest.getMessage().isUserMessage()) return;
            if (traiterLiaison(chatId, messageText)) return;
            List<PhotoSize> photos = telegramRequest.getMessage().getPhoto();
            List<Media> mediaList = new ArrayList<>();
            String caption = null;

            if (photos != null && !photos.isEmpty()) {
                caption = telegramRequest.getMessage().getCaption();
                if (caption == null) caption = "Que vois-tu dans cette image ?";

                // La dernière photo est la plus grande
                PhotoSize photo = photos.get(photos.size() - 1);
                File file = telegramClient.execute(new GetFile(photo.getFileId()));
                try (InputStream is = telegramClient.downloadFileAsStream(file)) {
                    mediaList.add(new Media(Media.Format.IMAGE_JPEG,
                            new ByteArrayResource(is.readAllBytes())));
                }
            }

            String query = messageText != null ? messageText : caption;
            if (query == null) return;

            UserMessage userMessage = UserMessage.builder()
                    .text(query)
                    .media(mediaList)
                    .build();
            sendTypingQuestion(chatId);
            String answer = aiAgent.chat(new Prompt(userMessage), chatId);
            sendTextMessage(chatId, answer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Renvoie true si le message est traité ici et ne doit pas aller à l'IA. */
    private boolean traiterLiaison(String chatId, String texte) throws TelegramApiException {
        String[] mots = texte == null ? new String[]{""} : texte.trim().split("\\s+");
        if (mots[0].equals("/link")) {
            String reponse = mots.length != 2 ? "Utilisation : /link CODE"
                    : linkService.lier(chatId, mots[1])
                    .map(c -> "Compte lié : " + c.nom())
                    .orElse("Code invalide ou expiré. Générez-en un nouveau sur le site.");
            sendTextMessage(chatId, reponse);
            return true;
        }
        if (mots[0].equals("/unlink")) {
            linkService.delier(chatId);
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

    private void sendTypingQuestion(String chatId) throws TelegramApiException {
        telegramClient.execute(SendChatAction.builder()
                .chatId(chatId)
                .action("typing")
                .build());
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