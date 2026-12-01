package com.spring2025.vietchefs.services.chatbot;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class FaqCatalog {
    private static final Set<String> LOCALES = Set.of("vi", "en");
    private final String version;
    private final String hash;
    private final Map<String, Entry> entries = new HashMap<>();
    private final Map<List<String>, Entry> questions = new HashMap<>();

    private FaqCatalog(Contents contents, String hash) {
        this.version = contents.version();
        this.hash = hash;
        if (version == null || version.isBlank() || contents.entries().isEmpty()) {
            throw new IllegalArgumentException("Incomplete FAQ catalog");
        }
        for (Entry entry : contents.entries()) {
            if (!LOCALES.contains(entry.locale()) || entry.id().isBlank()
                    || entry.answer().isBlank() || entry.source().isBlank()
                    || entries.putIfAbsent(entry.id(), entry) != null) {
                throw new IllegalArgumentException("Invalid or duplicate FAQ entry");
            }
            register(entry, entry.question());
            entry.aliases().forEach(alias -> register(entry, alias));
        }
    }

    public static FaqCatalog load(ObjectMapper mapper) {
        try (var input = new ClassPathResource("docs/chatbot-faq.json").getInputStream()) {
            byte[] content = input.readAllBytes();
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
            return new FaqCatalog(mapper.readValue(content, Contents.class), hash);
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Cannot load chatbot FAQ catalog", ex);
        }
    }

    private void register(Entry entry, String question) {
        String normalized = normalize(question);
        if (normalized.isBlank() || question.length() > 500
                || questions.putIfAbsent(List.of(entry.locale(), normalized), entry) != null) {
            throw new IllegalArgumentException("Empty or duplicate FAQ question");
        }
    }

    static String normalize(String question) {
        String lowered = Normalizer.normalize(question.toLowerCase(Locale.ROOT), Normalizer.Form.NFC);
        return lowered.replaceAll("(?U)\\s+", " ").strip().replaceFirst("[?!.]+$", "").stripTrailing();
    }

    Entry match(String locale, String normalizedQuestion) {
        return questions.get(List.of(locale, normalizedQuestion));
    }

    Entry entry(String id) {
        return entries.get(id);
    }

    List<Entry> entries() {
        return entries.values().stream().sorted(java.util.Comparator.comparing(Entry::id)).toList();
    }

    String version() {
        return version;
    }

    String hash() {
        return hash;
    }

    private record Contents(String version, List<Entry> entries) {}
    record Entry(String id, String locale, String question, List<String> aliases, String answer, String source) {}
}
