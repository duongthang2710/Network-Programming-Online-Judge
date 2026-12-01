package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

class RepresentativeQuestionHandlersTest {

    private final List<QuestionHandler> handlers = List.of(
            new Q1511Handler(),
            new Q1512Handler(),
            new Q1521Handler(),
            new Q1522Handler(),
            new Q1531Handler(),
            new Q1532Handler(),
            new Q1541Handler(),
            new Q1551Handler(),
            new Q1552Handler(),
            new Q1561Handler(),
            new Q1562Handler(),
            new Q1611Handler(),
            new Q1612Handler(),
            new Q1621Handler(),
            new Q1622Handler(),
            new Q1631Handler(),
            new Q1711Handler(),
            new Q1712Handler(),
            new Q2211Handler()
            , new Q2011Handler(), new Q2021Handler(), new Q2031Handler(),
            new Q2041Handler(), new Q2051Handler(), new Q2061Handler(),
            new Q2111Handler(), new Q2121Handler(), new Q2131Handler(), new Q2133Handler(),
            new Jnp953Handler(), new Jnp954Handler(), new Jnp963Handler()
    );

    @Test
    void generatesReproducibleChallengesAndAcceptsCanonicalAnswers() {
        for (QuestionHandler handler : handlers) {
            for (long seed = 0; seed < 1_000; seed++) {
                var first = handler.generate(seed);
                var second = handler.generate(seed);
                assertThat(first).isEqualTo(second);
                assertThat(first.payload()).isNotBlank();
                assertThat(handler.judge(first.expectedAnswer(), first.expectedAnswer()))
                        .as(handler.alias())
                        .isEqualTo(Verdict.ACCEPTED);
            }
        }
    }

    @Test
    void classifiesWrongAndMalformedAnswers() {
        for (QuestionHandler handler : handlers) {
            var challenge = handler.generate(42L);
            assertThat(handler.judge(challenge.expectedAnswer(), "not-the-answer"))
                    .isIn(Verdict.WRONG_ANSWER, Verdict.FORMAT_ERROR);
            assertThat(handler.judge(challenge.expectedAnswer(), ""))
                    .isEqualTo(Verdict.FORMAT_ERROR);
        }
    }

    @Test
    void followsPublishedExamplesForTextNormalization() {
        assertThat(Q1532Handler.frequencies(
                "Payment Account Account ticket REFUND REFUND customer Payment ticket customer ticket."
        )).isEqualTo("account=2|customer=2|payment=2|refund=2|ticket=3");
        assertThat(Q1621Handler.slug("REFUND ticket  Payment."))
                .isEqualTo("refund-ticket-payment");
    }
}
