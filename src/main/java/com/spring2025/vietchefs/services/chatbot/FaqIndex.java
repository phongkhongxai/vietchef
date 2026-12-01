package com.spring2025.vietchefs.services.chatbot;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.SimpleVectorStoreContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FaqIndex {
    private static final Logger LOGGER = LoggerFactory.getLogger(FaqIndex.class);
    private final SimpleVectorStore store;

    private FaqIndex(SimpleVectorStore store) {
        this.store = store;
    }

    public static FaqIndex load(boolean enabled, Path path, FaqCatalog catalog, GeminiFaqClient client, ObjectMapper mapper) {
        if (!enabled || !client.isConfigured()) return new FaqIndex(null);
        try {
            Snapshot snapshot = mapper.readValue(path.toFile(), Snapshot.class);
            if (!catalog.version().equals(snapshot.version()) || !catalog.hash().equals(snapshot.hash())
                    || !GeminiFaqClient.EMBEDDING_MODEL.equals(snapshot.model())
                    || snapshot.dimensions() != GeminiFaqClient.DIMENSIONS || snapshot.vectors() == null
                    || snapshot.vectors().size() != catalog.entries().size()
                    || catalog.entries().stream().anyMatch(entry -> !GeminiFaqClient.validVector(snapshot.vectors().get(entry.id())))) {
                throw new IllegalArgumentException("Index does not match the FAQ catalog");
            }
            return new FaqIndex(new LoadedVectorStore(client, catalog, snapshot.vectors()));
        } catch (IOException | RuntimeException ex) {
            LOGGER.warn("chatbot_index_unavailable catalog={}", catalog.version());
            return new FaqIndex(null);
        }
    }

    boolean isReady() {
        return store != null;
    }

    List<String> find(String question, String locale) {
        if (!isReady()) throw GeminiFaqClient.unavailable();
        return store.similaritySearch(SearchRequest.builder().query(question).topK(3)
                        .filterExpression("locale == '" + locale + "'").build())
                .stream().map(Document::getId).toList();
    }

    public static void rebuildFromEnvironment() {
        String key = System.getenv("GEMINI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("Set GEMINI_API_KEY before rebuilding the chatbot index");
        String path = System.getenv().getOrDefault("CHATBOT_INDEX_PATH", "data/chatbot-index.json");
        ObjectMapper mapper = new ObjectMapper();
        FaqCatalog catalog = FaqCatalog.load(mapper);
        try {
            rebuild(Path.of(path), catalog, new GeminiFaqClient(key, mapper), mapper);
            LOGGER.info("chatbot_index_built catalog={} entries={}", catalog.version(), catalog.entries().size());
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot publish chatbot index", ex);
        }
    }

    static void rebuild(Path path, FaqCatalog catalog, EmbeddingModel model, ObjectMapper mapper) throws IOException {
        Map<String, float[]> vectors = new LinkedHashMap<>();
        for (var entry : catalog.entries()) {
            float[] embedding = model.embed(new Document("title: " + entry.question() + " | text: " + entry.answer()));
            if (!GeminiFaqClient.validVector(embedding)) throw GeminiFaqClient.unavailable();
            vectors.put(entry.id(), embedding);
        }
        var snapshot = new Snapshot(catalog.version(), catalog.hash(), GeminiFaqClient.EMBEDDING_MODEL,
                GeminiFaqClient.DIMENSIONS, vectors);
        Path target = path.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(target.getParent(), "chatbot-index-", ".tmp");
        try {
            mapper.writeValue(temp.toFile(), snapshot);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private record Snapshot(String version, String hash, String model, int dimensions, Map<String, float[]> vectors) {}

    private static final class LoadedVectorStore extends SimpleVectorStore {
        private LoadedVectorStore(EmbeddingModel model, FaqCatalog catalog, Map<String, float[]> vectors) {
            super(SimpleVectorStore.builder(model));
            for (var entry : catalog.entries()) {
                store.put(entry.id(), new SimpleVectorStoreContent(entry.id(), entry.answer(),
                        Map.of("locale", entry.locale()), vectors.get(entry.id())));
            }
        }
    }
}
