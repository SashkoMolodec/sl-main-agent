package com.sashkolearn.mainagent.api.telegram;

import com.sashkolearn.mainagent.domain.service.UserInteractionOrchestrator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.ParseMode;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Document;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

@Component
@Slf4j
public class TelegramChatBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {

    private final String botToken;
    private final TelegramClient telegramClient;
    private final UserInteractionOrchestrator orchestrator;

    public TelegramChatBot(
        @Value("${telegram.bot.token}") String botToken,
        TelegramClient telegramClient,
        UserInteractionOrchestrator orchestrator
    ) {
        this.botToken = botToken;
        this.telegramClient = telegramClient;
        this.orchestrator = orchestrator;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return this;
    }

    @Override
    public void consume(Update update) {
        try {
            if (update.hasMessage()) {
                long chatId = update.getMessage().getChatId();

                // Handle file upload
                if (update.getMessage().hasDocument()) {
                    handleDocumentUpload(chatId, update.getMessage().getDocument());
                    return;
                }

                // Handle text messages
                if (update.getMessage().hasText()) {
                    String text = update.getMessage().getText();
                    log.info("📩 Text from [{}]: {}", chatId, text);

                    String response = orchestrator.handleUserRequest(chatId, text);
                    sendMessage(chatId, response);
                }
            } else if (update.hasCallbackQuery()) {
                var callback = update.getCallbackQuery();
                String data = callback.getData();
                long chatId = callback.getMessage().getChatId();
                String queryId = callback.getId();

                log.info("👆 Click from [{}]: {}", chatId, data);

                // Answer callback query to remove loading state
                try {
                    var answerCallback = new org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery(queryId);
                    telegramClient.execute(answerCallback);
                } catch (TelegramApiException e) {
                    log.warn("Failed to answer callback query", e);
                }

                String response = orchestrator.handleCallback(chatId, data);
                sendMessage(chatId, response);
            }
        } catch (Exception e) {
            log.error("Unexpected error in consumer", e);
        }
    }

    private void handleDocumentUpload(long chatId, Document document) {
        String fileName = document.getFileName();

        // Check if it's a PDF
        if (fileName == null || !fileName.toLowerCase().endsWith(".pdf")) {
            sendMessage(chatId, "❌ Please upload a PDF file.");
            return;
        }

        log.info("📄 PDF uploaded from [{}]: {}", chatId, fileName);

        String response = orchestrator.handleFileUpload(chatId, document.getFileId(), fileName);
        sendMessage(chatId, response);
    }

    public void sendMessage(long chatId, String text) {
        try {
            SendMessage message = SendMessage.builder()
                .chatId(chatId)
                .text(text)
                .parseMode(ParseMode.MARKDOWN)
                .build();

            telegramClient.execute(message);
            log.info("✅ Sent message to chat {}", chatId);
        } catch (TelegramApiException e) {
            log.error("Failed to send message to chat {}", chatId, e);

            // Fallback: try sending without markdown
            try {
                SendMessage fallback = SendMessage.builder()
                    .chatId(chatId)
                    .text(text)
                    .build();

                telegramClient.execute(fallback);
                log.info("✅ Sent fallback message to chat {}", chatId);
            } catch (TelegramApiException ex) {
                log.error("Failed to send fallback message to chat {}", chatId, ex);
            }
        }
    }
}
