package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageEntry;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageManifest;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionSource;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

class QuestionCoverageAuditorTest {
    private static final String CHECKSUM = "a".repeat(64);
    private final QuestionCoverageAuditor auditor = new QuestionCoverageAuditor();

    @Test
    void acceptsExactSupportedCoverage() {
        var report = auditor.audit(List.of(source()), manifest(QuestionSupportStatus.SUPPORTED,
                "tcp-byte-checksum", null, CHECKSUM, ProtocolType.TCP_BYTE_RAW), List.of(handler()));

        assertThat(report.complete()).isTrue();
        assertThat(report.issues()).isEmpty();
        assertThat(report.statusCounts()).containsEntry(QuestionSupportStatus.SUPPORTED, 1L);
    }

    @Test
    void reportsStaleProtocolHandlerAndDecisionProblemsTogether() {
        var stale = manifest(QuestionSupportStatus.NEEDS_QUESTION_DECISION,
                null, null, "b".repeat(64), ProtocolType.UDP_DATA);
        var report = auditor.audit(List.of(source()), stale, List.of(handler()));

        assertThat(report.complete()).isFalse();
        assertThat(report.issues()).extracting(CoverageIssue::code)
                .containsExactlyInAnyOrder("PROTOCOL_MISMATCH", "STALE_SOURCE_CHECKSUM", "MISSING_DECISION_ID");
        assertThatThrownBy(() -> auditor.requireComplete(report))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("0/1 supported");
    }

    @Test
    void supportedStatusRequiresImplementationAndHandler() {
        var report = auditor.audit(List.of(source()), manifest(QuestionSupportStatus.SUPPORTED,
                null, null, CHECKSUM, ProtocolType.TCP_BYTE_RAW), List.of());

        assertThat(report.issues()).extracting(CoverageIssue::code)
                .containsExactlyInAnyOrder("MISSING_IMPLEMENTATION_KEY", "MISSING_HANDLER");
    }

    private static QuestionSource source() {
        return new QuestionSource(UUID.randomUUID(), 1511, "Q1511", "title", "private statement",
                ProtocolType.TCP_BYTE_RAW, "EASY", "APPROVED", false, "{}", CHECKSUM);
    }

    private static QuestionCoverageManifest manifest(
            QuestionSupportStatus status,
            String implementation,
            String decision,
            String checksum,
            ProtocolType protocol
    ) {
        return new QuestionCoverageManifest(1, List.of(new QuestionCoverageEntry(
                "Q1511", protocol, implementation, status, checksum, decision, Map.of())));
    }

    private static DeclarativeQuestionHandler handler() {
        return new DeclarativeQuestionHandler("Q1511", ProtocolType.TCP_BYTE_RAW,
                seed -> new GeneratedChallenge("1,2", "3"), AnswerComparators.integer());
    }
}
