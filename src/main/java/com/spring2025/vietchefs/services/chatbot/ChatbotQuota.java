package com.spring2025.vietchefs.services.chatbot;

import com.spring2025.vietchefs.models.exception.VchefApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ChatbotQuota {
    private static final DefaultRedisScript<Long> CONSUME = new DefaultRedisScript<>("""
            local count = redis.call('INCR', KEYS[1])
            if count == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end
            return count
            """, Long.class);
    private final StringRedisTemplate redis;

    void consumeAccount(Long userId) {
        consume("chatbot:account:" + userId, 60, 5);
    }

    void consumeProject(int dailyLimit) {
        long quotaDay = LocalDate.now(ZoneId.of("America/Los_Angeles")).toEpochDay();
        consume("chatbot:project:" + quotaDay, 172800, dailyLimit);
    }

    private void consume(String key, int ttl, int limit) {
        Long count;
        try {
            count = redis.execute(CONSUME, List.of(key), Integer.toString(ttl));
        } catch (DataAccessException ex) {
            throw GeminiFaqClient.unavailable();
        }
        if (count == null) throw GeminiFaqClient.unavailable();
        if (count > limit) throw new VchefApiException(HttpStatus.TOO_MANY_REQUESTS, "Chatbot request limit reached.");
    }
}
