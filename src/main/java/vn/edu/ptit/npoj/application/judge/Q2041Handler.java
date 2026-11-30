package vn.edu.ptit.npoj.application.judge;

import java.util.SplittableRandom;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q2041Handler implements QuestionHandler {
    public String alias() { return "Q2041"; }
    public ProtocolType protocolType() { return ProtocolType.REST_METHOD; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        int id = random.nextInt(100, 1000);
        return new GeneratedChallenge("{\"id\":" + id + ",\"title\":\"Update task #" + random.nextInt(10, 100) + "\",\"status\":\"pending\"}", "done");
    }
    public Verdict judge(String expected, String submitted) {
        if (submitted == null || submitted.isBlank()) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expected, submitted);
    }
}
