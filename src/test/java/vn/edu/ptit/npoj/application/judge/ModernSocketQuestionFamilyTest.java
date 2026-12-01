package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

class ModernSocketQuestionFamilyTest {
    private final List<QuestionHandler> handlers =
            List.copyOf(new ModernSocketQuestionFamily().handlers());

    @Test
    void registersEveryMissingModernSocketAlias() {
        assertThat(handlers).extracting(QuestionHandler::alias).containsExactly(
                "Q1811", "Q1812", "Q1821", "Q1822", "Q1831", "Q1832",
                "Q1542", "Q1841", "Q1842", "Q1851", "Q1852", "Q1861",
                "Q1862", "Q1871", "Q1872", "Q1881", "Q1882", "Q1632",
                "Q1891", "Q1892");
    }

    @Test
    void generatesDeterministicallyAndAcceptsCanonicalAnswer() {
        for (QuestionHandler handler : handlers) {
            for (long seed = 0; seed < 300; seed++) {
                var challenge = handler.generate(seed);
                assertThat(handler.generate(seed)).as(handler.alias()).isEqualTo(challenge);
                assertThat(challenge.payload()).isNotBlank();
                assertThat(handler.judge(challenge.expectedAnswer(), challenge.expectedAnswer()))
                        .as(handler.alias()).isEqualTo(Verdict.ACCEPTED);
                assertThat(handler.judge(challenge.expectedAnswer(), "wrong"))
                        .as(handler.alias()).isIn(Verdict.WRONG_ANSWER, Verdict.FORMAT_ERROR);
            }
        }
    }

    @Test
    void followsPublishedSocketExamples() {
        assertThat(ModernSocketAlgorithms.primePositionChecksum(
                new int[]{12, 45, 255, 8, 19, 20}))
                .isEqualTo("primeSum=319;xor=209");
        assertThat(ModernSocketAlgorithms.validHexPackets("0A-1F-29|10-20-31"))
                .isEqualTo("valid=1;payloadBytes=2");
        assertThat(ModernSocketAlgorithms.topBigrams(
                "payment ticket payment ticket refund."))
                .isEqualTo("payment_ticket=2|ticket_payment=1|ticket_refund=1");
        assertThat(ModernSocketAlgorithms.invoices("I400:2:120.50|I401:6:90.00"))
                .isEqualTo("total=781.00;large=1");
        assertThat(ModernSocketAlgorithms.percentileAndAboveAverage(
                new int[]{10, 20, 30, 40, 100}))
                .isEqualTo("p90=100;aboveAvg=1");
        assertThat(ModernSocketAlgorithms.longestIncreasingSegment(
                new int[]{4, 9, 12, 3, 8}))
                .isEqualTo("segment=4,9,12;length=3;sum=25");
        assertThat(ModernSocketAlgorithms.normalizeQuery(
                "role=risk%20team&user=alice"))
                .isEqualTo("role=risk team;user=alice");
    }
}
