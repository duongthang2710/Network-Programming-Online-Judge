package vn.edu.ptit.npoj.application.judge;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageEntry;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageManifest;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.QuestionSource;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

@Component
public class QuestionCoverageBootstrapper {
    public QuestionCoverageManifest bootstrap(
            List<QuestionSource> sources,
            Collection<QuestionHandler> handlers,
            QuestionCoverageManifest existing
    ) {
        Map<String, QuestionHandler> handlersByAlias = handlers.stream().collect(Collectors.toMap(
                QuestionHandler::alias, Function.identity(),
                (left, right) -> { throw new IllegalStateException("Duplicate handler: " + left.alias()); }
        ));
        Map<String, QuestionCoverageEntry> existingByAlias = new HashMap<>();
        if (existing != null) {
            for (QuestionCoverageEntry entry : existing.questions()) {
                if (existingByAlias.putIfAbsent(entry.alias(), entry) != null) {
                    throw new IllegalStateException("Duplicate existing coverage alias: " + entry.alias());
                }
            }
        }

        List<QuestionCoverageEntry> entries = sources.stream()
                .sorted(Comparator.comparing(QuestionSource::alias))
                .map(source -> entry(source, handlersByAlias.get(source.alias()), existingByAlias.get(source.alias())))
                .toList();
        return new QuestionCoverageManifest(QuestionCoverageManifest.CURRENT_SCHEMA_VERSION, entries);
    }

    private static QuestionCoverageEntry entry(
            QuestionSource source,
            QuestionHandler handler,
            QuestionCoverageEntry existing
    ) {
        if (handler != null && handler.protocolType() != source.protocolType()) {
            throw new IllegalStateException("Handler protocol mismatch for " + source.alias());
        }
        boolean current = existing != null && source.checksum().equals(existing.sourceChecksum())
                && existing.protocolType() == source.protocolType();
        if (current) return existing;
        if (handler != null) {
            return new QuestionCoverageEntry(
                    source.alias(), source.protocolType(), "static:" + handler.getClass().getSimpleName(),
                    QuestionSupportStatus.SUPPORTED, source.checksum(), null, Map.of());
        }
        return new QuestionCoverageEntry(
                source.alias(), source.protocolType(), null, QuestionSupportStatus.UNASSESSED,
                source.checksum(), null, Map.of());
    }
}
