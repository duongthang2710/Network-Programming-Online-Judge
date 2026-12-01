package vn.edu.ptit.npoj.application.judge;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

@Component
public class QuestionHandlerFamilyCatalog {
    private final List<QuestionHandlerFamily> families;

    public QuestionHandlerFamilyCatalog(List<QuestionHandlerFamily> families) {
        this.families = List.copyOf(families);
    }

    public List<QuestionHandler> merge(Collection<QuestionHandler> staticHandlers) {
        Map<String, QuestionHandler> merged = new LinkedHashMap<>();
        for (QuestionHandler handler : staticHandlers) {
            add(merged, handler, "static handlers");
        }
        for (QuestionHandlerFamily family : families) {
            if (family.name() == null || family.name().isBlank()) {
                throw new IllegalStateException("Question handler family name is required");
            }
            Collection<QuestionHandler> handlers = family.handlers();
            if (handlers == null) {
                throw new IllegalStateException("Question handler family returned null: " + family.name());
            }
            for (QuestionHandler handler : handlers) add(merged, handler, family.name());
        }
        return List.copyOf(merged.values());
    }

    private static void add(
            Map<String, QuestionHandler> handlers, QuestionHandler handler, String source
    ) {
        if (handler == null || handler.alias() == null || handler.protocolType() == null) {
            throw new IllegalStateException("Invalid question handler from " + source);
        }
        if (handlers.putIfAbsent(handler.alias(), handler) != null) {
            throw new IllegalStateException("Duplicate question handler alias "
                    + handler.alias() + " from " + source);
        }
    }
}
