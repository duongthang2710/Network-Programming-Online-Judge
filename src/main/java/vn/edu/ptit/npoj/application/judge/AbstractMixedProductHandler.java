package vn.edu.ptit.npoj.application.judge;

import java.util.SplittableRandom;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

abstract class AbstractMixedProductHandler implements QuestionHandler {
    private final String alias;
    private final String profile;
    AbstractMixedProductHandler(String alias, String profile) { this.alias = alias; this.profile = profile; }
    public String alias() { return alias; }
    public ProtocolType protocolType() { return ProtocolType.MIXED; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        String id = "P" + random.nextInt(10_000, 100_000);
        String code = "SKU" + random.nextInt(100, 1_000);
        String discountCode = "SALE" + random.nextInt(100_000, 1_000_000);
        int discount = discountCode.chars().filter(Character::isDigit).map(value -> value - '0').sum();
        return new GeneratedChallenge(profile + "|" + id + "|" + code + "|" + discountCode,
                Integer.toString(discount));
    }
    public Verdict judge(String expected, String submitted) {
        if (submitted == null || !submitted.matches("\\d+")) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expected, submitted);
    }
}
