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
public class Q1612Handler implements QuestionHandler {

    @Override
    public String alias() {
        return "Q1612";
    }

    @Override
    public ProtocolType protocolType() {
        return ProtocolType.UDP_DATA;
    }

    @Override
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        int[] values = random.ints(random.nextInt(8, 17), 0, 1000).toArray();
        String payload = Arrays.stream(values)
                .mapToObj(Integer::toString)
                .collect(Collectors.joining(","));
        long checksum = 0;
        for (int index = 0; index < values.length; index++) {
            checksum = (checksum + (long) (index + 1) * values[index]) % 100_000;
        }
        return new GeneratedChallenge(payload, Long.toString(checksum));
    }

    @Override
    public Verdict judge(String expectedAnswer, String submittedAnswer) {
        if (submittedAnswer == null || !submittedAnswer.trim().matches("\\d{1,5}")) {
            return Verdict.FORMAT_ERROR;
        }
        return ExactTextJudge.compare(expectedAnswer, submittedAnswer);
    }
}
