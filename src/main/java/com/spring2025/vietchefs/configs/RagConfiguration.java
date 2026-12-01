package com.spring2025.vietchefs.configs;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring2025.vietchefs.services.chatbot.FaqCatalog;
import com.spring2025.vietchefs.services.chatbot.FaqIndex;
import com.spring2025.vietchefs.services.chatbot.GeminiFaqClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ChatbotProperties.class)
public class RagConfiguration {
    @Bean
    FaqCatalog faqCatalog(ObjectMapper mapper) {
        return FaqCatalog.load(mapper);
    }

    @Bean
    GeminiFaqClient geminiFaqClient(ChatbotProperties properties, ObjectMapper mapper) {
        return new GeminiFaqClient(properties.apiKey(), mapper);
    }

    @Bean
    FaqIndex faqIndex(ChatbotProperties properties, FaqCatalog catalog, GeminiFaqClient client, ObjectMapper mapper) {
        return FaqIndex.load(properties.enabled(), properties.indexPath(), catalog, client, mapper);
    }
}
