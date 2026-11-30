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
public class Q2061Handler implements QuestionHandler {
    public String alias() { return "Q2061"; }
    public ProtocolType protocolType() { return ProtocolType.REST_PATH; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        int offset = random.nextInt(10, 100);
        String payload = IntStream.range(1, 5).mapToObj(id -> "{\"id\":" + id + ",\"name\":\"Product" + (offset + id) + "\",\"priceVND\":" + random.nextInt(1_000_000, 20_000_001) + "}").collect(Collectors.joining(",", "[", "]"));
        return new GeneratedChallenge(payload, "1|USD");
    }
    public Verdict judge(String expected, String submitted) {
        if (submitted == null || !submitted.matches("\\d+\\|USD")) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expected, submitted);
    }
}
