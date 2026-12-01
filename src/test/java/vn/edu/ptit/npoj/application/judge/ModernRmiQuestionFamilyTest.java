package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

class ModernRmiQuestionFamilyTest {
    private final List<QuestionHandler> handlers =
            List.copyOf(new ModernRmiQuestionFamily().handlers());

    @Test
    void coversAllModernRmiAliasesNotAlreadyStatic() {
        assertThat(handlers).extracting(QuestionHandler::alias).containsExactly(
                "Q1721", "Q1722", "Q1731", "Q1732", "Q1741", "Q1742",
                "Q1911", "Q1912", "Q1921", "Q1922", "Q1931", "Q1932",
                "Q1941", "Q1942");
    }

    @Test
    void generatesDeterministicallyAndAcceptsCanonicalAnswers() {
        for (QuestionHandler handler : handlers) {
            for (long seed = 0; seed < 300; seed++) {
                var challenge = handler.generate(seed);
                assertThat(handler.generate(seed)).as(handler.alias()).isEqualTo(challenge);
                assertThat(handler.judge(challenge.expectedAnswer(), challenge.expectedAnswer()))
                        .as(handler.alias()).isEqualTo(Verdict.ACCEPTED);
                assertThat(handler.judge(challenge.expectedAnswer(), "wrong"))
                        .as(handler.alias()).isIn(Verdict.WRONG_ANSWER, Verdict.FORMAT_ERROR);
            }
        }
    }
}
