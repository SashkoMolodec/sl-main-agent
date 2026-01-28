package com.sashkolearn.mainagent.domain.service;

import com.sashkolearn.mainagent.messaging.producer.AnalyzeNoteTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.AskQuestionTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.SyncNotesTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.dto.AnalyzeNoteTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.AskQuestionTaskDto;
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

        if (rawInput.startsWith("/analyze")) {
            return handleAnalyzeCommand(chatId);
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
}
