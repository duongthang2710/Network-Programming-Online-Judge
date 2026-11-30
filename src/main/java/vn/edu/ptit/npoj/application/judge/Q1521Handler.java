package vn.edu.ptit.npoj.application.judge;

import java.util.Arrays;
import java.util.SplittableRandom;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1521Handler implements QuestionHandler {

    @Override
    public String alias() {
        return "Q1521";
    }

    @Override
    public ProtocolType protocolType() {
        return ProtocolType.TCP_DATA;
    }

    @Override
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        int[] values = random.ints(random.nextInt(8, 21), -500, 501).toArray();
        String payload = Arrays.stream(values)
                .mapToObj(Integer::toString)
                .collect(Collectors.joining(","));
        String expected = "%d;%d;%d".formatted(
                Arrays.stream(values).min().orElseThrow(),
                Arrays.stream(values).max().orElseThrow(),
                Arrays.stream(values).sum()
        );
        return new GeneratedChallenge(payload, expected);
    }

    @Override
    public Verdict judge(String expectedAnswer, String submittedAnswer) {
        if (submittedAnswer == null || !submittedAnswer.trim().matches("-?\\d+;-?\\d+;-?\\d+")) {
            return Verdict.FORMAT_ERROR;
        }
        return ExactTextJudge.compare(expectedAnswer, submittedAnswer);
    }
}
