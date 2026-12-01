package vn.edu.ptit.npoj.application.judge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageEntry;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageManifest;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.QuestionSource;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

@Component
public class QuestionCoverageAuditor {
    public QuestionCoverageReport audit(
            List<QuestionSource> sources,
            QuestionCoverageManifest manifest,
            Collection<QuestionHandler> handlers
    ) {
        List<CoverageIssue> issues = new ArrayList<>();
        if (manifest.schemaVersion() != QuestionCoverageManifest.CURRENT_SCHEMA_VERSION) {
            issues.add(new CoverageIssue("SCHEMA_VERSION", null,
                    "Unsupported coverage schema version: " + manifest.schemaVersion()));
        }

        Map<String, QuestionSource> sourcesByAlias = indexSources(sources, issues);
        Map<String, QuestionCoverageEntry> entries = indexEntries(manifest.questions(), issues);
        Map<String, QuestionHandler> handlersByAlias = indexHandlers(handlers, issues);

        for (QuestionSource source : sources) {
            QuestionCoverageEntry entry = entries.get(source.alias());
            if (entry == null) {
                issues.add(issue("MISSING_MANIFEST_ENTRY", source.alias(), "Question is absent from coverage manifest"));
                continue;
            }
            if (entry.protocolType() != source.protocolType()) {
                issues.add(issue("PROTOCOL_MISMATCH", source.alias(), "Coverage protocol differs from source bank"));
            }
            if (!source.checksum().equals(entry.sourceChecksum())) {
                issues.add(issue("STALE_SOURCE_CHECKSUM", source.alias(), "Coverage entry does not match source version"));
            }
            validateStatus(entry, handlersByAlias.get(source.alias()), issues);
        }

        for (QuestionCoverageEntry entry : manifest.questions()) {
            if (!sourcesByAlias.containsKey(entry.alias())) {
                issues.add(issue("UNKNOWN_MANIFEST_ENTRY", entry.alias(), "Coverage alias is absent from source bank"));
            }
        }
        for (QuestionHandler handler : handlers) {
            if (!sourcesByAlias.containsKey(handler.alias())) {
                issues.add(issue("ORPHAN_HANDLER", handler.alias(), "Handler alias is absent from source bank"));
            }
        }

        Map<QuestionSupportStatus, Long> counts = new EnumMap<>(QuestionSupportStatus.class);
        for (QuestionCoverageEntry entry : manifest.questions()) {
            counts.merge(entry.status(), 1L, Long::sum);
        }
        return new QuestionCoverageReport(sources.size(), counts, issues);
    }

    public void requireComplete(QuestionCoverageReport report) {
        if (!report.complete()) {
            throw new IllegalStateException("Question coverage is incomplete: " + report.issues().size()
                    + " issue(s), " + report.statusCounts().getOrDefault(QuestionSupportStatus.SUPPORTED, 0L)
                    + "/" + report.sourceQuestions() + " supported");
        }
    }

    private static void validateStatus(
            QuestionCoverageEntry entry,
            QuestionHandler handler,
            List<CoverageIssue> issues
    ) {
        if (entry.status() == QuestionSupportStatus.SUPPORTED) {
            if (entry.implementationKey() == null) {
                issues.add(issue("MISSING_IMPLEMENTATION_KEY", entry.alias(),
                        "Supported question does not declare an implementation key"));
            }
            if (handler == null) {
                issues.add(issue("MISSING_HANDLER", entry.alias(), "Supported question has no runtime handler"));
            } else if (handler.protocolType() != entry.protocolType()) {
                issues.add(issue("HANDLER_PROTOCOL_MISMATCH", entry.alias(),
                        "Handler protocol differs from coverage manifest"));
            }
        }
        if (entry.status() == QuestionSupportStatus.NEEDS_QUESTION_DECISION
                && entry.decisionId() == null) {
            issues.add(issue("MISSING_DECISION_ID", entry.alias(),
                    "Question decision status requires a decision packet id"));
        }
    }

    private static Map<String, QuestionSource> indexSources(
            List<QuestionSource> sources,
            List<CoverageIssue> issues
    ) {
        Map<String, QuestionSource> indexed = new HashMap<>();
        for (QuestionSource source : sources) {
            if (indexed.putIfAbsent(source.alias(), source) != null) {
                issues.add(issue("DUPLICATE_SOURCE_ALIAS", source.alias(), "Source bank contains duplicate alias"));
            }
        }
        return indexed;
    }

    private static Map<String, QuestionHandler> indexHandlers(
            Collection<QuestionHandler> handlers,
            List<CoverageIssue> issues
    ) {
        Map<String, QuestionHandler> indexed = new HashMap<>();
        var duplicates = new HashSet<String>();
        for (QuestionHandler handler : handlers) {
            if (indexed.putIfAbsent(handler.alias(), handler) != null && duplicates.add(handler.alias())) {
                issues.add(issue("DUPLICATE_HANDLER", handler.alias(), "Multiple handlers declare the same alias"));
            }
        }
        return indexed;
    }

    private static Map<String, QuestionCoverageEntry> indexEntries(
            List<QuestionCoverageEntry> entries,
            List<CoverageIssue> issues
    ) {
        Map<String, QuestionCoverageEntry> indexed = new HashMap<>();
        for (QuestionCoverageEntry entry : entries) {
            if (indexed.putIfAbsent(entry.alias(), entry) != null) {
                issues.add(issue("DUPLICATE_MANIFEST_ALIAS", entry.alias(),
                        "Coverage manifest contains duplicate alias"));
            }
        }
        return indexed;
    }

    private static CoverageIssue issue(String code, String alias, String message) {
        return new CoverageIssue(code, alias, message);
    }
}
