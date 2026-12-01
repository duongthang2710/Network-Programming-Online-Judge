package vn.edu.ptit.npoj.application.judge.algorithm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

class NumericAlgorithmsTest {
    @Test
    void computesStatisticsWithDeclaredTieBreaks() {
        assertThat(NumericAlgorithms.median(new int[]{9, 1, 4, 2})).isEqualByComparingTo(new BigDecimal("3"));
        assertThat(NumericAlgorithms.median(new int[]{9, 1, 4})).isEqualByComparingTo(new BigDecimal("4"));
        assertThat(NumericAlgorithms.nearestRankPercentile(new int[]{1, 3, 5, 7, 9}, 90)).isEqualTo(9);
        assertThat(NumericAlgorithms.topKFrequent(new int[]{4, 2, 4, 2, 9, 4, 9}, 2))
                .containsExactly(4, 2);
    }

    @Test
    void separatesSubsequenceFromContiguousRun() {
        int[] values = {3, 4, 1, 2, 8, 5, 6};
        assertThat(NumericAlgorithms.longestIncreasingSubsequenceLength(values)).isEqualTo(4);
        assertThat(NumericAlgorithms.longestIncreasingRun(values)).isEqualTo(3);
        assertThat(NumericAlgorithms.slidingMedians(new int[]{1, 9, 2, 8}, 2))
                .containsExactly(new BigDecimal("5"), new BigDecimal("5.5"), new BigDecimal("5"));
    }

    @Test
    void lisMatchesQuadraticReferenceAcrossRandomInputs() {
        var random = new SplittableRandom(20261201L);
        for (int sample = 0; sample < 1_000; sample++) {
            int[] values = random.ints(random.nextInt(0, 40), -20, 21).toArray();
            assertThat(NumericAlgorithms.longestIncreasingSubsequenceLength(values))
                    .isEqualTo(referenceLis(values));
        }
    }

    @Test
    void validatesBoundaries() {
        assertThat(NumericAlgorithms.gcd(-54, 24)).isEqualTo(6);
        assertThat(NumericAlgorithms.isPrime(2)).isTrue();
        assertThat(NumericAlgorithms.isPrime(49)).isFalse();
        assertThatThrownBy(() -> NumericAlgorithms.median(new int[0]))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> NumericAlgorithms.nearestRankPercentile(new int[]{1}, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static int referenceLis(int[] values) {
        int[] lengths = new int[values.length];
        Arrays.fill(lengths, 1);
        int answer = 0;
        for (int current = 0; current < values.length; current++) {
            for (int previous = 0; previous < current; previous++) {
                if (values[previous] < values[current]) {
                    lengths[current] = Math.max(lengths[current], lengths[previous] + 1);
                }
            }
            answer = Math.max(answer, lengths[current]);
        }
        return answer;
    }
}
