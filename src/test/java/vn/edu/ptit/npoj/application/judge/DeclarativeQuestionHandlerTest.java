package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class DeclarativeQuestionHandlerTest {
    @Test
    void namespacesSeedsAndDelegatesComparison() {
        var first = handler("Q1512");
        var second = handler("Q1811");

        assertThat(first.generate(42)).isEqualTo(first.generate(42));
        assertThat(first.generate(42)).isNotEqualTo(second.generate(42));
        assertThat(first.judge("42", "42")).isEqualTo(Verdict.ACCEPTED);
        assertThat(first.judge("42", "forty-two")).isEqualTo(Verdict.FORMAT_ERROR);
    }

    @Test
    void rejectsInvalidDefinitionsAndGeneratorOutput() {
        assertThatThrownBy(() -> handler("private-question"))
                .isInstanceOf(IllegalArgumentException.class);
        var invalid = new DeclarativeQuestionHandler("Q1512", ProtocolType.TCP_BYTE_RAW,
                seed -> new GeneratedChallenge("", "answer"), AnswerComparators.exactText());
        assertThatThrownBy(() -> invalid.generate(1)).isInstanceOf(IllegalStateException.class);
    }

    private static DeclarativeQuestionHandler handler(String alias) {
        return new DeclarativeQuestionHandler(alias, ProtocolType.TCP_BYTE_RAW,
                seed -> new GeneratedChallenge(Long.toString(seed), "42"),
                AnswerComparators.integer());
    }
}
