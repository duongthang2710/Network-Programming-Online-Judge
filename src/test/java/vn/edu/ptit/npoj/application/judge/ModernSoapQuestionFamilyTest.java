package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

class ModernSoapQuestionFamilyTest {
    private final List<QuestionHandler> handlers =
            List.copyOf(new ModernSoapQuestionFamily().handlers());

    @Test
    void coversAllModernSoapAliasesNotAlreadyStatic() {
        assertThat(handlers).extracting(QuestionHandler::alias).containsExactly(
                "Q2212", "Q2213", "Q2241", "Q2242", "Q2221", "Q2222", "Q2223",
                "Q2251", "Q2252", "Q2231", "Q2232", "Q2233", "Q2261", "Q2262");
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
