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
public class Q1511Handler implements QuestionHandler {

    @Override
    public String alias() {
        return "Q1511";
    }

    @Override
    public ProtocolType protocolType() {
        return ProtocolType.TCP_BYTE_RAW;
    }

    @Override
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        int[] values = IntStream.range(0, random.nextInt(8, 33))
                .map(index -> random.nextInt(256))
                .toArray();
        String payload = IntStream.of(values)
                .mapToObj(Integer::toString)
                .collect(Collectors.joining(","));
        int checksum = IntStream.of(values).sum() & 0xff;
        return new GeneratedChallenge(payload, Integer.toString(checksum));
    }

    @Override
    public Verdict judge(String expectedAnswer, String submittedAnswer) {
        if (submittedAnswer == null || !submittedAnswer.trim().matches("\\d{1,3}")) {
            return Verdict.FORMAT_ERROR;
        }
        return ExactTextJudge.compare(expectedAnswer, submittedAnswer);
    }
}
