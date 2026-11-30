package vn.edu.ptit.npoj.application.judge;

import java.util.Locale;
import java.util.SplittableRandom;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q2131Handler implements QuestionHandler {
    public String alias() { return "Q2131"; }
    public ProtocolType protocolType() { return ProtocolType.GRPC_OBJECT; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        double price = PhaseFourValues.round2(random.nextDouble(100, 5_000));
        double tax = PhaseFourValues.round2(random.nextDouble(1, 25));
        double discount = PhaseFourValues.round2(random.nextDouble(1, 100));
        String payload = String.format(Locale.ROOT, "{\"name\":\"Product_%d\",\"price\":%.2f,\"taxRate\":%.2f,\"discount\":%.2f}", random.nextInt(100, 999), price, tax, discount);
        return new GeneratedChallenge(payload, PhaseFourValues.decimal(PhaseFourValues.round2(price * (1 + tax / 100) - discount)));
    }
    public Verdict judge(String expected, String submitted) {
        try { return Math.abs(Double.parseDouble(expected) - Double.parseDouble(submitted)) <= 0.01 ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER; }
        catch (RuntimeException exception) { return Verdict.FORMAT_ERROR; }
    }
}
