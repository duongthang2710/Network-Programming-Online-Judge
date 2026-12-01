package vn.edu.ptit.npoj.application.judge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageManifest;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

@Component
public class QuestionImplementationCatalog {
    private final Map<String, QuestionImplementation> implementations;

    public QuestionImplementationCatalog(List<QuestionImplementation> implementations) {
        Map<String, QuestionImplementation> indexed = new HashMap<>();
        for (QuestionImplementation implementation : implementations) {
            if (implementation.key() == null || implementation.key().isBlank()) {
                throw new IllegalStateException("Question implementation key is required");
            }
            if (indexed.putIfAbsent(implementation.key(), implementation) != null) {
                throw new IllegalStateException("Duplicate question implementation key: " + implementation.key());
            }
        }
        this.implementations = Map.copyOf(indexed);
    }

    public List<QuestionHandler> merge(
            Collection<QuestionHandler> staticHandlers,
            QuestionCoverageManifest manifest
    ) {
        Map<String, QuestionHandler> handlers = new LinkedHashMap<>();
        for (QuestionHandler handler : staticHandlers) add(handlers, handler);
        for (var entry : manifest.questions()) {
            if (entry.status() != QuestionSupportStatus.SUPPORTED || handlers.containsKey(entry.alias())) continue;
            QuestionImplementation implementation = implementations.get(entry.implementationKey());
            if (implementation == null) {
                throw new IllegalStateException("Unknown implementation key for " + entry.alias()
                        + ": " + entry.implementationKey());
            }
            if (!implementation.supportedProtocols().contains(entry.protocolType())) {
                throw new IllegalStateException("Implementation " + implementation.key()
                        + " does not support protocol " + entry.protocolType());
            }
            QuestionHandler handler = implementation.create(entry);
            if (!entry.alias().equals(handler.alias()) || entry.protocolType() != handler.protocolType()) {
                throw new IllegalStateException("Implementation returned mismatched handler for " + entry.alias());
            }
            add(handlers, handler);
        }
        return List.copyOf(handlers.values());
    }

    private static void add(Map<String, QuestionHandler> handlers, QuestionHandler handler) {
        if (handlers.putIfAbsent(handler.alias(), handler) != null) {
            throw new IllegalStateException("Duplicate question handler: " + handler.alias());
        }
    }
}
