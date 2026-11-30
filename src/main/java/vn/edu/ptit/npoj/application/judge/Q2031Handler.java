package vn.edu.ptit.npoj.application.judge;

import java.util.Locale;
import java.util.SplittableRandom;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q2031Handler implements QuestionHandler {
    public String alias() { return "Q2031"; }
    public ProtocolType protocolType() { return ProtocolType.REST_OBJECT; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        double price = PhaseFourValues.round2(random.nextDouble(20, 2_000));
        double tax = PhaseFourValues.round2(random.nextDouble(1, 25));
        double discount = PhaseFourValues.round2(random.nextDouble(1, 60));
        String payload = String.format(Locale.ROOT, "{\"name\":\"Product%d\",\"price\":%.2f,\"taxRate\":%.2f,\"discount\":%.2f}", random.nextInt(100, 999), price, tax, discount);
        double answer = PhaseFourValues.round2(price * (1 + tax / 100) * (1 - discount / 100));
        return new GeneratedChallenge(payload, PhaseFourValues.decimal(answer));
    }
    public Verdict judge(String expected, String submitted) {
        try { return Math.abs(Double.parseDouble(expected) - Double.parseDouble(submitted)) <= 0.01 ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER; }
        catch (RuntimeException exception) { return Verdict.FORMAT_ERROR; }
    }
}
