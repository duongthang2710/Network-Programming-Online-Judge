package vn.edu.ptit.npoj.application.judge;

import java.util.Arrays;
import java.util.SplittableRandom;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.judge.algorithm.NumericAlgorithms;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1611Handler implements QuestionHandler {
    public String alias() { return "Q1611"; }
    public ProtocolType protocolType() { return ProtocolType.UDP_DATA; }

    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        int[] values = random.ints(random.nextInt(8, 21), 0, 1_000).toArray();
        String payload = Arrays.stream(values).mapToObj(Integer::toString).collect(Collectors.joining(","));
        return new GeneratedChallenge(payload, NumericAlgorithms.median(values).toPlainString());
    }

    public Verdict judge(String expected, String submitted) {
        try {
            return new java.math.BigDecimal(expected).compareTo(new java.math.BigDecimal(submitted)) == 0
                    ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
        } catch (RuntimeException exception) {
            return Verdict.FORMAT_ERROR;
        }
    }
}
