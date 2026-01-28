package com.sashkolearn.mainagent.domain.service;

import com.sashkolearn.mainagent.messaging.producer.AnalyzeAiTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.AnalyzeNoteTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.AskQuestionTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.FindNotesTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.SyncNotesTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.dto.AnalyzeAiTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.AnalyzeNoteTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.AskQuestionTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.FindNotesTaskDto;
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
    private final AskQuestionTaskProducer askQuestionTaskProducer;
    private final AnalyzeNoteTaskProducer analyzeNoteTaskProducer;
    private final AnalyzeAiTaskProducer analyzeAiTaskProducer;
    private final FindNotesTaskProducer findNotesTaskProducer;

    public String handleUserRequest(Long chatId, String rawInput) {
        log.info("Handling user request from chat {}: {}", chatId, rawInput);


        if (rawInput.startsWith("/quiz")) {
            return handleQuizCommand(chatId, rawInput);
        }

        if (rawInput.startsWith("/sync")) {
            return handleSyncCommand(chatId);
        }

        if (rawInput.startsWith("/ask")) {
            return handleAskCommand(chatId, rawInput);
        }

        if (rawInput.startsWith("/ai-analyze")) {
            return handleAnalyzeAiCommand(chatId);
        }

        if (rawInput.startsWith("/analyze")) {
            return handleAnalyzeCommand(chatId);
        }

        if (rawInput.startsWith("/find")) {
            return handleFindCommand(chatId, rawInput);
        }

        return "Unknown command";
    }

    public String handleCallback(Long chatId, String data) {
        log.info("Handling callback from chat {}: {}", chatId, data);
        return "Unknown action";
    }

    public String handleFileUpload(Long chatId, String fileId, String fileName) {
        log.info("Handling file upload from chat {}: {}", chatId, fileName);
        return bookUploadFlowService.handleBookUpload(chatId, fileId, fileName);
    }

    private String handleQuizCommand(Long chatId, String command) {
        // TODO: Implement quiz flow
        return "🎯 піжди";
    }

    private String handleSyncCommand(Long chatId) {
        log.info("Starting /sync command for chat {}", chatId);

        SyncNotesTaskDto task = new SyncNotesTaskDto(chatId);
        syncNotesTaskProducer.send(task);

        return "🔄 cинхронізуєси...";
    }

    private String handleAskCommand(Long chatId, String rawInput) {
        String question = rawInput.length() > "/ask".length()
                ? rawInput.substring("/ask".length()).trim()
                : "";

        if (question.isEmpty()) {
            return "шось спитай";
        }

        log.info("Starting /ask command for chat {} with question: {}", chatId, question);

        AskQuestionTaskDto task = new AskQuestionTaskDto(chatId, question);
        askQuestionTaskProducer.send(task);

        return "🤔 думаю думу...";
    }

    private String handleAnalyzeCommand(Long chatId) {
        log.info("Starting /analyze command for chat {}", chatId);

        AnalyzeNoteTaskDto task = new AnalyzeNoteTaskDto(chatId);
        analyzeNoteTaskProducer.send(task);

        return "🔍 аналізую...";
    }

    private String handleAnalyzeAiCommand(Long chatId) {
        log.info("Starting /ai-analyze command for chat {}", chatId);

        AnalyzeAiTaskDto task = new AnalyzeAiTaskDto(chatId);
        analyzeAiTaskProducer.send(task);

        return "🧠 глибоко аналізую...";
    }

    private String handleFindCommand(Long chatId, String rawInput) {
        String query = rawInput.length() > "/find".length()
                ? rawInput.substring("/find".length()).trim()
                : "";

        if (query.isEmpty()) {
            return "Usage: /find <query>";
        }

        log.info("Starting /find command for chat {} with query: {}", chatId, query);

        FindNotesTaskDto task = new FindNotesTaskDto(chatId, query);
        findNotesTaskProducer.send(task);

        return "🔎 шукаю...";
    }
}
