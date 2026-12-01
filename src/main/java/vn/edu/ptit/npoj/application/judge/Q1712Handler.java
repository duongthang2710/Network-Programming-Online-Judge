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
public class Q1712Handler implements QuestionHandler {
    public String alias() { return "Q1712"; }
    public ProtocolType protocolType() { return ProtocolType.RMI_BYTE; }

    public GeneratedChallenge generate(long seed) {
        int[] values = new SplittableRandom(seed).ints(32, 0, 256).toArray();
        int checksum = IntStream.of(values).reduce(0, (left, right) -> left ^ right);
        return new GeneratedChallenge(IntStream.of(values).mapToObj(Integer::toString)
                .collect(Collectors.joining(",")), Integer.toString(checksum));
    }

    public Verdict judge(String expected, String submitted) {
        if (submitted == null || !submitted.matches("\\d{1,3}")) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expected, submitted);
    }
}
