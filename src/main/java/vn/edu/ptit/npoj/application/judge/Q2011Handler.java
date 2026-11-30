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
public class Q2011Handler implements QuestionHandler {
    public String alias() { return "Q2011"; }
    public ProtocolType protocolType() { return ProtocolType.REST_DATA; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        int[] values = IntStream.range(0, random.nextInt(8, 20)).map(i -> random.nextInt(-500, 1001)).toArray();
        return new GeneratedChallenge(IntStream.of(values).mapToObj(Integer::toString).collect(Collectors.joining(",")), Integer.toString(IntStream.of(values).sum()));
    }
    public Verdict judge(String expected, String submitted) {
        if (submitted == null || !submitted.trim().matches("-?\\d+")) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expected, submitted);
    }
}
