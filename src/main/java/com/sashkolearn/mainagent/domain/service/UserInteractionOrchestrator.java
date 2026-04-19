package com.sashkolearn.mainagent.domain.service;

import com.sashkolearn.mainagent.messaging.producer.AnalyzeAiTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.AnalyzeNoteTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.AskQuestionTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.FindNotesTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.GenerateQuizTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.GetQuizTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.ReadTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.SearchQuizzesTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.SyncNotesTaskProducer;
import com.sashkolearn.mainagent.messaging.producer.dto.AnalyzeAiTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.AnalyzeNoteTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.AskQuestionTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.FindNotesTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.GenerateQuizTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.GetQuizTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.ReadTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.SearchQuizzesTaskDto;
import com.sashkolearn.mainagent.messaging.producer.dto.SyncNotesTaskDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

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
    private final ReadTaskProducer readTaskProducer;
    private final SearchQuizzesTaskProducer searchQuizzesTaskProducer;
    private final GenerateQuizTaskProducer generateQuizTaskProducer;
    private final GetQuizTaskProducer getQuizTaskProducer;
    private final QuizFlowService quizFlowService;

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

        if (rawInput.startsWith("/ai_analyze")) {
            return handleAnalyzeAiCommand(chatId);
        }

        if (rawInput.startsWith("/analyze")) {
            return handleAnalyzeCommand(chatId);
        }

        if (rawInput.startsWith("/find")) {
            return handleFindCommand(chatId, rawInput);
        }

        if (rawInput.startsWith("/read")) {
            return handleReadCommand(chatId, rawInput);
        }

        return "Unknown command";
    }

    public String handleCallback(Long chatId, String data) {
        log.info("Handling callback from chat {}: {}", chatId, data);

        if (data.startsWith("quiz:")) {
            return handleQuizCallback(chatId, data);
        }

        return "Unknown action";
    }

    public void handlePollAnswer(Long userId, String pollId, java.util.List<Integer> selectedOptions) {
        log.info("Handling poll answer from user {}: pollId={}, options={}", userId, pollId, selectedOptions);
        quizFlowService.handlePollAnswer(userId, pollId, selectedOptions);
    }

    private String handleQuizCallback(Long chatId, String data) {
        String[] parts = data.split(":");

        if (parts.length < 2) {
            return "❌ Невірний формат callback";
        }

        String action = parts[1];

        return switch (action) {
            case "select" -> {
                // quiz:select:<quizId>
                if (parts.length < 3) {
                    yield "❌ Невірний формат callback";
                }
                UUID quizId = UUID.fromString(parts[2]);
                log.info("User selected quiz {} in chat {}", quizId, chatId);

                GetQuizTaskDto task = new GetQuizTaskDto(chatId, quizId);
                getQuizTaskProducer.send(task);

                yield "📖 завантажую квіз...";
            }
            case "new" -> {
                // quiz:new - get topic and keyNoteName from session
                String topic = sessionService.getPendingQuizTopic(chatId);
                if (topic == null) {
                    yield "❌ Тема не знайдена. Спробуй /quiz <topic> заново.";
                }
                String keyNoteName = sessionService.getPendingQuizKeyNote(chatId);
                log.info("User wants new quiz on topic '{}' with keyNote '{}' in chat {}", topic, keyNoteName, chatId);

                GenerateQuizTaskDto task = new GenerateQuizTaskDto(chatId, topic, keyNoteName);
                generateQuizTaskProducer.send(task);

                yield "🎯 генерую квіз...";
            }
            default -> "❌ Невідома дія";
        };
    }

    public String handleFileUpload(Long chatId, String fileId, String fileName) {
        log.info("Handling file upload from chat {}: {}", chatId, fileName);
        return bookUploadFlowService.handleBookUpload(chatId, fileId, fileName);
    }

    private String handleQuizCommand(Long chatId, String command) {
        String args = command.length() > "/quiz".length()
                ? command.substring("/quiz".length()).trim()
                : "";

        if (args.isEmpty()) {
            return "Usage: /quiz <topic> [-key <noteName>]";
        }

        // Parse -key flag
        String topic;
        String keyNoteName = null;

        int keyIndex = args.indexOf(" -key ");
        if (keyIndex != -1) {
            topic = args.substring(0, keyIndex).trim();
            keyNoteName = args.substring(keyIndex + 6).trim();
        } else {
            topic = args;
        }

        if (topic.isEmpty()) {
            return "Usage: /quiz <topic> [-key <noteName>]";
        }

        log.info("Starting /quiz command for chat {} with topic: '{}', keyNote: '{}'", chatId, topic, keyNoteName);

        // Save topic and keyNoteName for later use
        sessionService.savePendingQuizTopic(chatId, topic);
        sessionService.savePendingQuizKeyNote(chatId, keyNoteName);

        // Search for existing quizzes
        SearchQuizzesTaskDto task = new SearchQuizzesTaskDto(chatId, topic, keyNoteName);
        searchQuizzesTaskProducer.send(task);

        return "🔎 шукаю квізи...";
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

    private String handleReadCommand(Long chatId, String rawInput) {
        String url = rawInput.length() > "/read".length()
                ? rawInput.substring("/read".length()).trim()
                : "";

        if (url.isEmpty()) {
            return "надішли URL або файл (.md/.txt)";
        }

        log.info("Starting /read command for chat {} with url: {}", chatId, url);

        ReadTaskDto task = new ReadTaskDto(chatId, url, null, null);
        readTaskProducer.send(task);

        return "📖 читаю...";
    }

    public String handleReadWithFile(Long chatId, String fileContent, String fileName) {
        log.info("Starting /read with file for chat {}: {}", chatId, fileName);

        ReadTaskDto task = new ReadTaskDto(chatId, null, fileContent, fileName);
        readTaskProducer.send(task);

        return "📖 читаю...";
    }
}
