package com.sashkolearn.mainagent.domain.service;

import com.sashkolearn.mainagent.messaging.producer.SyncNotesTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.dto.SyncNotesTaskDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserInteractionOrchestrator {

    private final BookUploadFlowService bookUploadFlowService;
    private final SessionManagementService sessionService;
    private final SyncNotesTaskProducer syncNotesTaskProducer;

    public String handleUserRequest(Long chatId, String rawInput) {
        log.info("Handling user request from chat {}: {}", chatId, rawInput);

        // Handle commands
        if (rawInput.startsWith("/start")) {
            return handleStartCommand(chatId);
        }

        if (rawInput.startsWith("/help")) {
            return handleHelpCommand();
        }

        if (rawInput.startsWith("/mybooks")) {
            return handleMyBooksCommand(chatId);
        }

        if (rawInput.startsWith("/quiz")) {
            return handleQuizCommand(chatId, rawInput);
        }

        if (rawInput.startsWith("/sync")) {
            return handleSyncCommand(chatId);
        }

        // Default response
        return "Unknown command. Try /start, /help, /mybooks, /quiz, or /sync";
    }

    public String handleCallback(Long chatId, String data) {
        log.info("Handling callback from chat {}: {}", chatId, data);

        if (data.startsWith("CHAPTER:")) {
            return handleChapterSelection(chatId, data);
        }

        if (data.startsWith("ANSWER:")) {
            return handleAnswerSubmission(chatId, data);
        }

        if (data.startsWith("NEXT_QUIZ")) {
            return handleNextQuiz(chatId);
        }

        return "Unknown action";
    }

    public String handleFileUpload(Long chatId, String fileId, String fileName) {
        log.info("Handling file upload from chat {}: {}", chatId, fileName);
        return bookUploadFlowService.handleBookUpload(chatId, fileId, fileName);
    }

    private String handleStartCommand(Long chatId) {
        return """
            👋 Welcome to *Sashko-Learn*!

            I help you learn from technical programming books using AI-generated quizzes.

            *How it works:*
            1. Upload a PDF book
            2. I'll analyze and extract chapters
            3. Select a chapter to study
            4. Take quizzes to test your knowledge

            *Commands:*
            /help - Show this help message
            /mybooks - List your uploaded books
            /quiz - Start a quiz

            📚 *Upload a PDF book to get started!*
            """;
    }

    private String handleHelpCommand() {
        return """
            *Sashko-Learn Help*

            *Commands:*
            /start - Show welcome message
            /help - Show this help
            /mybooks - List your uploaded books
            /quiz - Start a quiz session
            /sync - Sync markdown notes to database

            *Usage:*
            1. Upload a PDF book as a document
            2. Wait for chapter analysis
            3. Select a chapter from the list
            4. Take quizzes to learn!
            5. Use /sync to synchronize your notes

            Need more help? Contact @sashkomusic
            """;
    }

    private String handleMyBooksCommand(Long chatId) {
        // TODO: Implement listing books from Redis
        String currentBookId = sessionService.getCurrentBook(chatId);

        if (currentBookId == null) {
            return "📚 You haven't uploaded any books yet. Send me a PDF file to get started!";
        }

        return String.format(
            "📚 *Your current book:* %s\n\n_Upload another PDF to start a new book._",
            currentBookId
        );
    }

    private String handleQuizCommand(Long chatId, String command) {
        // TODO: Implement quiz flow
        return "🎯 Quiz feature coming soon! For now, upload a book and I'll analyze it for you.";
    }

    private String handleChapterSelection(Long chatId, String data) {
        // TODO: Implement chapter selection
        String chapterId = data.substring("CHAPTER:".length());
        return "Chapter " + chapterId + " selected. Quiz generation coming soon!";
    }

    private String handleAnswerSubmission(Long chatId, String data) {
        // TODO: Implement answer submission
        return "Answer submitted!";
    }

    private String handleNextQuiz(Long chatId) {
        // TODO: Implement next quiz
        return "Next quiz coming soon!";
    }

    private String handleSyncCommand(Long chatId) {
        log.info("Starting /sync command for chat {}", chatId);

        // Send task to Kafka
        SyncNotesTaskDto task = new SyncNotesTaskDto(chatId);
        syncNotesTaskProducer.send(task);

        return "🔄 cинхронізуєси...";
    }
}
