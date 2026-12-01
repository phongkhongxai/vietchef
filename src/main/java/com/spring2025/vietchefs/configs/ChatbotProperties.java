package com.spring2025.vietchefs.configs;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties("chatbot")
public record ChatbotProperties(boolean enabled, String apiKey,
                                Path indexPath, int dailyLimit) {
    public ChatbotProperties {
        if (dailyLimit < 1 || dailyLimit > 30) {
            throw new IllegalArgumentException("Chatbot daily limit must be between 1 and 30");
        }
    }

    @Override
    public String toString() {
        return "ChatbotProperties[enabled=" + enabled + ", dailyLimit=" + dailyLimit + "]";
    }
}
