package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.judge.algorithm.CryptoAlgorithms;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

class ModernRestFoundationQuestionFamilyTest {
    private final Map<String, QuestionHandler> handlers = new ModernRestFoundationQuestionFamily().handlers()
            .stream().collect(Collectors.toMap(QuestionHandler::alias, Function.identity()));

    @Test
    void registersFoundationAliases() {
        assertThat(handlers.keySet()).containsExactlyInAnyOrderElementsOf(List.of(
                "Q2012", "Q2022", "Q2032", "Q2071", "Q2072",
                "Q2081", "Q2082", "Q2091", "Q2092"));
    }

    @Test
    void generatedAnswersAreDeterministicAndAcceptedAcrossSeeds() {
        handlers.forEach((alias, handler) -> {
            for (long seed = 0; seed < 300; seed++) {
                var first = handler.generate(seed);
                var second = handler.generate(seed);
                assertThat(second).isEqualTo(first);
                if (!Set.of("Q2082", "Q2091").contains(alias)) {
                    assertThat(handler.judge(first.expectedAnswer(), first.expectedAnswer()))
                            .as("%s seed %s", alias, seed).isEqualTo(Verdict.ACCEPTED);
                }
            }
        });
    }

    @Test
    void hmacQuestionVerifiesStudentBoundSignature() {
        QuestionHandler handler = handlers.get("Q2082");
        var challenge = handler.generate(2082);
        String[] fields = challenge.expectedAnswer().split("\\|", 3);
        String studentCode = "B21DCCN001";
        String signature = CryptoAlgorithms.hmacSha256Hex(
                fields[0], fields[1] + ":" + fields[2] + ":" + studentCode);

        assertThat(handler.judge(challenge.expectedAnswer(), signature + "|" + studentCode))
                .isEqualTo(Verdict.ACCEPTED);
        assertThat(handler.judge(challenge.expectedAnswer(), signature + "|B21DCCN002"))
                .isEqualTo(Verdict.WRONG_ANSWER);
    }

    @Test
    void pathQuestionAcceptsEveryInvoiceIdReturnedByPhaseOne() {
        QuestionHandler handler = handlers.get("Q2091");
        var challenge = handler.generate(2091);

        assertThat(challenge.expectedAnswer()).isEqualTo("1,2,3,4|USD");
        for (int id = 1; id <= 4; id++) {
            assertThat(handler.judge(challenge.expectedAnswer(), id + "|USD"))
                    .isEqualTo(Verdict.ACCEPTED);
        }
        assertThat(handler.judge(challenge.expectedAnswer(), "5|USD"))
                .isEqualTo(Verdict.WRONG_ANSWER);
    }
}
