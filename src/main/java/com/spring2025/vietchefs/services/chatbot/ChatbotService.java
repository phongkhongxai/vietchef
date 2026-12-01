package com.spring2025.vietchefs.services.chatbot;

import com.spring2025.vietchefs.configs.ChatbotProperties;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.models.payload.responseModel.ChatboxResponse;
import com.spring2025.vietchefs.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class ChatbotService {
    private static final Set<String> GREETINGS = Set.of("hi", "hello", "xin chào", "chào");
    private static final Set<String> STAFF_REQUESTS = Set.of("ask staff", "contact support", "hỏi nhân viên", "liên hệ hỗ trợ");

    private final ChatbotProperties properties;
    private final FaqCatalog catalog;
    private final FaqIndex index;
    private final GeminiFaqClient gemini;
    private final ChatbotQuota quota;
    private final UserRepository users;

    public ChatboxResponse processMessage(Long userId, String message, String locale) {
        long start = System.nanoTime();
        try {
            var response = answer(userId, message, locale);
            log.info("chatbot result={} durationMs={} catalog={}", response.isSuggestContactAdmin() ? "support" : "ok",
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start), catalog.version());
            return response;
        } catch (VchefApiException ex) {
            log.info("chatbot result={} durationMs={} catalog={}", ex.getStatus().value(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start), catalog.version());
            throw ex;
        }
    }

    private ChatboxResponse answer(Long userId, String message, String locale) {
        if (!properties.enabled()) throw GeminiFaqClient.unavailable();
        if (!users.existsByIdAndIsBannedFalseAndIsDeleteFalse(userId)) {
            throw new VchefApiException(HttpStatus.FORBIDDEN, "This account cannot use the chatbot.");
        }
        quota.consumeAccount(userId);
        boolean vietnamese = "vi".equals(locale);
        String normalized = FaqCatalog.normalize(message);
        if (GREETINGS.contains(normalized)) {
            return new ChatboxResponse(vietnamese ? "Xin chào! Tôi có thể giải đáp các câu hỏi thường gặp về VietChef."
                    : "Hello! I can help with frequently asked questions about VietChef.", false);
        }
        if (STAFF_REQUESTS.contains(normalized)) {
            return new ChatboxResponse(vietnamese ? "Chọn Liên hệ hỗ trợ để trò chuyện với nhân viên VietChef."
                    : "Choose Contact support to chat with VietChef staff.", true);
        }
        var approved = catalog.match(locale, normalized);
        if (approved == null) return decline(vietnamese);
        if (!index.isReady()) throw GeminiFaqClient.unavailable();

        quota.consumeProject(properties.dailyLimit());
        // The outbound request starts from the catalog. It never uses the incoming message.
        var candidates = index.find(approved.question(), approved.locale()).stream()
                .map(catalog::entry).filter(Objects::nonNull).filter(entry -> approved.locale().equals(entry.locale()))
                .toList();
        if (candidates.stream().noneMatch(entry -> approved.id().equals(entry.id()))) return decline(vietnamese);
        return gemini.select(approved.question(), candidates).filter(approved.id()::equals)
                .map(id -> new ChatboxResponse(approved.answer(), false))
                .orElseGet(() -> decline(vietnamese));
    }

    private static ChatboxResponse decline(boolean vietnamese) {
        return new ChatboxResponse(vietnamese ? "Câu này chưa có trong FAQ VietChef. Bạn có thể liên hệ hỗ trợ."
                : "This question isn't covered by the VietChef FAQ. You can contact support.", true);
    }
}
