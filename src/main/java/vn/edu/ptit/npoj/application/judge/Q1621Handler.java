package vn.edu.ptit.npoj.application.judge;

import java.util.Locale;
import java.util.SplittableRandom;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1621Handler implements QuestionHandler {

    private static final String[] WORDS = {
            "refund", "ticket", "payment", "customer", "shipping", "account"
    };

    @Override
    public String alias() {
        return "Q1621";
    }

    @Override
    public ProtocolType protocolType() {
        return ProtocolType.UDP_STRING;
    }

    @Override
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        var text = new StringBuilder();
        for (int index = 0; index < random.nextInt(8, 17); index++) {
            if (index > 0) {
                text.append(random.nextBoolean() ? " " : "  ");
            }
            String word = WORDS[random.nextInt(WORDS.length)];
            text.append(random.nextBoolean() ? word.toUpperCase(Locale.ROOT) : word);
            if (random.nextInt(5) == 0) {
                text.append(random.nextBoolean() ? ',' : '.');
            }
        }
        String payload = text.toString();
        return new GeneratedChallenge(payload, slug(payload));
    }

    @Override
    public Verdict judge(String expectedAnswer, String submittedAnswer) {
        if (submittedAnswer == null || !submittedAnswer.trim().matches("[a-z0-9]+(-[a-z0-9]+)*")) {
            return Verdict.FORMAT_ERROR;
        }
        return ExactTextJudge.compare(expectedAnswer, submittedAnswer);
    }

    static String slug(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9 ]", " ")
                .trim()
                .replaceAll(" +", "-");
    }
}
