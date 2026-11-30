package vn.edu.ptit.npoj.application.judge;

import java.util.SplittableRandom;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1541Handler implements QuestionHandler {
    private static final Pattern ANSWER = Pattern.compile("\\d+\\|[A-Za-z0-9_-]+\\|\\d+\\.\\d{2}\\|\\d+");

    public String alias() { return "Q1541"; }
    public ProtocolType protocolType() { return ProtocolType.TCP_OBJECT; }

    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        int id = random.nextInt(1_000, 10_000);
        String name = "Network Product " + random.nextInt(10, 100);
        double price = PhaseFourValues.round2(random.nextDouble(25, 2_500));
        int discount = random.nextInt(5, 51);
        String prefix = id + "|" + PhaseFourValues.encode(name) + "|";
        String payload = prefix + PhaseFourValues.decimal(price) + "|" + discount;
        String expected = prefix + PhaseFourValues.decimal(
                PhaseFourValues.round2(price * (100 - discount) / 100.0)) + "|" + discount;
        return new GeneratedChallenge(payload, expected);
    }

    public Verdict judge(String expectedAnswer, String submittedAnswer) {
        if (submittedAnswer == null || !ANSWER.matcher(submittedAnswer.trim()).matches()) {
            return Verdict.FORMAT_ERROR;
        }
        return ExactTextJudge.compare(expectedAnswer, submittedAnswer);
    }
}
