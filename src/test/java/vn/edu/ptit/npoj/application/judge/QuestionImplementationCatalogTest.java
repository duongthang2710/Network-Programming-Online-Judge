package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageEntry;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageManifest;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

class QuestionImplementationCatalogTest {
    @Test
    void mergesStaticAndManifestBackedHandlers() {
        var catalog = new QuestionImplementationCatalog(List.of(new TestImplementation()));
        var staticHandler = handler("Q1511", ProtocolType.TCP_BYTE_RAW);

        var result = catalog.merge(List.of(staticHandler), new QuestionCoverageManifest(1, List.of(
                entry("Q1511", "existing"), entry("Q1512", "integer-sum"))));

        assertThat(result).extracting(QuestionHandler::alias).containsExactly("Q1511", "Q1512");
        assertThat(result.get(1).generate(7).payload()).isNotBlank();
    }

    @Test
    void failsFastForUnknownOrProtocolIncompatibleImplementations() {
        var catalog = new QuestionImplementationCatalog(List.of(new TestImplementation()));
        assertThatThrownBy(() -> catalog.merge(List.of(), new QuestionCoverageManifest(1,
                List.of(entry("Q1512", "missing")))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Unknown implementation key");

        var incompatible = new QuestionCoverageEntry("Q1512", ProtocolType.UDP_DATA, "integer-sum",
                QuestionSupportStatus.SUPPORTED, "a".repeat(64), null, Map.of());
        assertThatThrownBy(() -> catalog.merge(List.of(), new QuestionCoverageManifest(1, List.of(incompatible))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("does not support protocol");
    }

    private static QuestionCoverageEntry entry(String alias, String implementation) {
        return new QuestionCoverageEntry(alias, ProtocolType.TCP_BYTE_RAW, implementation,
                QuestionSupportStatus.SUPPORTED, "a".repeat(64), null, Map.of("length", "12"));
    }

    private static QuestionHandler handler(String alias, ProtocolType protocol) {
        return new DeclarativeQuestionHandler(alias, protocol,
                seed -> new GeneratedChallenge(Long.toString(seed), "1"), AnswerComparators.integer());
    }

    private static final class TestImplementation implements QuestionImplementation {
        @Override public String key() { return "integer-sum"; }
        @Override public Set<ProtocolType> supportedProtocols() { return Set.of(ProtocolType.TCP_BYTE_RAW); }
        @Override public QuestionHandler create(QuestionCoverageEntry entry) {
            int length = Integer.parseInt(entry.parameters().get("length"));
            return new DeclarativeQuestionHandler(entry.alias(), entry.protocolType(),
                    seed -> new GeneratedChallenge(seed + ":" + length, "1"), AnswerComparators.integer());
        }
    }
}
