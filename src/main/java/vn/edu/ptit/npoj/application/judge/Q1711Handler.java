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
public class Q1711Handler implements QuestionHandler {
    public String alias() { return "Q1711"; }
    public ProtocolType protocolType() { return ProtocolType.RMI_BYTE; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        int[] values = IntStream.range(0, random.nextInt(20, 50)).map(i -> random.nextInt(256)).toArray();
        int[] counts = new int[256];
        for (int value : values) counts[value]++;
        int winner = values[0];
        for (int value : values) if (counts[value] > counts[winner]) winner = value;
        String payload = IntStream.of(values).mapToObj(Integer::toString).collect(Collectors.joining(","));
        return new GeneratedChallenge(payload, winner + ":" + counts[winner]);
    }
    public Verdict judge(String expectedAnswer, String submittedAnswer) {
        if (submittedAnswer == null || !submittedAnswer.trim().matches("\\d{1,3}:\\d+")) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expectedAnswer, submittedAnswer);
    }
}
