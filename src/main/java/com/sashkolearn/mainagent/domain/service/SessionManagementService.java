package com.sashkolearn.mainagent.domain.service;

import com.sashkolearn.mainagent.infrastructure.redis.RedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class SessionManagementService {

    private final RedisService redisService;

    private static final String SESSION_PREFIX = "session:";
    private static final String QUIZ_SESSION_PREFIX = "quiz_session:";
    private static final int SESSION_TTL = 3600; // 1 hour

    public void saveCurrentBook(Long chatId, String bookId) {
        String key = SESSION_PREFIX + chatId + ":current_book";
        redisService.set(key, bookId, SESSION_TTL);
        log.info("Saved current book {} for chat {}", bookId, chatId);
    }

    public String getCurrentBook(Long chatId) {
        String key = SESSION_PREFIX + chatId + ":current_book";
        return redisService.get(key);
    }

    public void saveQuizSession(Long chatId, Long chapterId, int currentQuestionIndex) {
        String key = QUIZ_SESSION_PREFIX + chatId;
        Map<String, String> session = Map.of(
            "chapterId", chapterId.toString(),
            "currentQuestion", String.valueOf(currentQuestionIndex)
        );
        redisService.setHash(key, session, 1800); // 30 minutes
        log.info("Saved quiz session for chat {}: chapter {}, question {}",
                 chatId, chapterId, currentQuestionIndex);
    }

    public Map<Object, Object> getQuizSession(Long chatId) {
        String key = QUIZ_SESSION_PREFIX + chatId;
        return redisService.getHash(key);
    }

    public void clearQuizSession(Long chatId) {
        String key = QUIZ_SESSION_PREFIX + chatId;
        redisService.delete(key);
        log.info("Cleared quiz session for chat {}", chatId);
    }
}
