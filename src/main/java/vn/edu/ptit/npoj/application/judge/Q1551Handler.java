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
public class Q1551Handler implements QuestionHandler {
    public String alias() { return "Q1551"; }
    public ProtocolType protocolType() { return ProtocolType.TCP_GZIP; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        int[] values = IntStream.range(0, random.nextInt(8, 25))
                .map(ignored -> random.nextInt(-500, 501)).toArray();
        String payload = IntStream.of(values).mapToObj(Integer::toString)
                .collect(Collectors.joining(","));
        return new GeneratedChallenge(payload, Integer.toString(IntStream.of(values).sum()));
    }
    public Verdict judge(String expectedAnswer, String submittedAnswer) {
        if (submittedAnswer == null || !submittedAnswer.trim().matches("-?\\d+")) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expectedAnswer, submittedAnswer);
    }
}
