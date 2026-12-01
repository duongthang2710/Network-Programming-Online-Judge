package vn.edu.ptit.npoj.domain.judge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.attempt.Verdict;

class AnswerComparatorsTest {
    @Test
    void distinguishesWrongAnswersFromMalformedAnswers() {
        var comparator = AnswerComparators.integer();

        assertThat(comparator.compare("42", "0042")).isEqualTo(Verdict.ACCEPTED);
        assertThat(comparator.compare("42", "41")).isEqualTo(Verdict.WRONG_ANSWER);
        assertThat(comparator.compare("42", "4.2")).isEqualTo(Verdict.FORMAT_ERROR);
        assertThat(comparator.compare("42", null)).isEqualTo(Verdict.FORMAT_ERROR);
    }

    @Test
    void appliesInclusiveDecimalToleranceWithoutAcceptingNonNumbers() {
        var comparator = AnswerComparators.decimal(new BigDecimal("0.01"));

        assertThat(comparator.compare("10.00", "10.01")).isEqualTo(Verdict.ACCEPTED);
        assertThat(comparator.compare("10.00", "10.011")).isEqualTo(Verdict.WRONG_ANSWER);
        assertThat(comparator.compare("10.00", "NaN")).isEqualTo(Verdict.FORMAT_ERROR);
        assertThatThrownBy(() -> AnswerComparators.decimal(new BigDecimal("-0.01")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void comparesUnorderedTokensAsMultisets() {
        var comparator = AnswerComparators.unorderedTokens(",");

        assertThat(comparator.compare("a,b,a", "b,a,a")).isEqualTo(Verdict.ACCEPTED);
        assertThat(comparator.compare("a,b,a", "b,a")).isEqualTo(Verdict.WRONG_ANSWER);
        assertThat(comparator.compare("a,b", "a,,b")).isEqualTo(Verdict.FORMAT_ERROR);
    }
}
