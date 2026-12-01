package vn.edu.ptit.npoj.application.judge;

import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1512Handler implements QuestionHandler {
    public String alias() { return "Q1512"; }
    public ProtocolType protocolType() { return ProtocolType.TCP_BYTE_RAW; }

    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        String payload = IntStream.range(0, random.nextInt(4, 10))
                .mapToObj(ignored -> IntStream.range(0, random.nextInt(3, 13))
                        .mapToObj(bit -> random.nextBoolean() ? "1" : "0")
                        .collect(Collectors.joining()))
                .collect(Collectors.joining("|"));
        long ones = payload.chars().filter(value -> value == '1').count();
        long zeros = payload.chars().filter(value -> value == '0').count();
        return new GeneratedChallenge(payload, "ones=" + ones + ";zeros=" + zeros);
    }

    public Verdict judge(String expected, String submitted) {
        if (submitted == null || !submitted.trim().matches("ones=\\d+;zeros=\\d+")) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expected, submitted);
    }
}
