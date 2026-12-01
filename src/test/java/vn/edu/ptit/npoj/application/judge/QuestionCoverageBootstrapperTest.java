package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageEntry;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageManifest;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionSource;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

class QuestionCoverageBootstrapperTest {
    @TempDir
    Path tempDirectory;

    @Test
    void marksRuntimeHandlersSupportedAndResetsStaleEntries() {
        var existing = new QuestionCoverageManifest(1, List.of(new QuestionCoverageEntry(
                "Q1512", ProtocolType.TCP_BYTE_RAW, "old", QuestionSupportStatus.NEEDS_QUESTION_DECISION,
                "b".repeat(64), "DEC-1", Map.of("old", "value"))));
        var handler = new DeclarativeQuestionHandler("Q1511", ProtocolType.TCP_BYTE_RAW,
                seed -> new GeneratedChallenge("payload", "1"), AnswerComparators.integer());

        var result = new QuestionCoverageBootstrapper().bootstrap(
                List.of(source("Q1512"), source("Q1511")), List.of(handler), existing);

        assertThat(result.questions()).extracting(QuestionCoverageEntry::alias)
                .containsExactly("Q1511", "Q1512");
        assertThat(result.questions().get(0).status()).isEqualTo(QuestionSupportStatus.SUPPORTED);
        assertThat(result.questions().get(1).status()).isEqualTo(QuestionSupportStatus.UNASSESSED);
        assertThat(result.questions().get(1).decisionId()).isNull();
    }

    @Test
    void writesAtomicallyAndCanBeReadBack() throws Exception {
        Path target = tempDirectory.resolve("private/coverage.json");
        var manifest = new QuestionCoverageManifest(1, List.of(new QuestionCoverageEntry(
                "Q1511", ProtocolType.TCP_BYTE_RAW, "static:Q1511Handler", QuestionSupportStatus.SUPPORTED,
                "a".repeat(64), null, Map.of())));
        var mapper = JsonMapper.builder().build();

        new QuestionCoverageManifestWriter(mapper).write(target, manifest);

        assertThat(Files.readString(target)).doesNotContain("statement", "expectedAnswer");
        assertThat(new QuestionCoverageManifestReader(mapper).read(target).questions())
                .singleElement().extracting(QuestionCoverageEntry::alias).isEqualTo("Q1511");
    }

    private static QuestionSource source(String alias) {
        return new QuestionSource(UUID.randomUUID(), 1, alias, "private", "private",
                ProtocolType.TCP_BYTE_RAW, "EASY", "APPROVED", false, "{}", "a".repeat(64));
    }
}
