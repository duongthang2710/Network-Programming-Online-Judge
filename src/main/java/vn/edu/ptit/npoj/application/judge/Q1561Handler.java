package vn.edu.ptit.npoj.application.judge;

import java.util.SplittableRandom;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1561Handler implements QuestionHandler {
    public static final String FRAME_SEPARATOR = "\u001f";
    public String alias() { return "Q1561"; }
    public ProtocolType protocolType() { return ProtocolType.TCP_NIO; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        String[] frames = {"nio-" + random.nextInt(100, 999), "frame-" + random.nextInt(100, 999), "utf8-đường-truyền"};
        String joined = String.join("", frames);
        int checksum = joined.chars().sum() % 100_000;
        return new GeneratedChallenge(String.join(FRAME_SEPARATOR, frames), "len=" + joined.length() + ";checksum=" + checksum);
    }
    public Verdict judge(String expectedAnswer, String submittedAnswer) {
        if (submittedAnswer == null || !submittedAnswer.trim().matches("len=\\d+;checksum=\\d+")) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expectedAnswer, submittedAnswer);
    }
}
