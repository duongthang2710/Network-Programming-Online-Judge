package vn.edu.ptit.npoj.application.judge;

import java.util.Locale;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1532Handler implements QuestionHandler {

    private static final String[] WORDS = {
            "account", "payment", "refund", "customer", "ticket", "shipping"
    };

    @Override
    public String alias() {
        return "Q1532";
    }

    @Override
    public ProtocolType protocolType() {
        return ProtocolType.TCP_CHARACTER;
    }

    @Override
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        var sentence = new StringBuilder();
        for (int index = 0; index < random.nextInt(10, 21); index++) {
            String word = WORDS[random.nextInt(WORDS.length)];
            if (random.nextBoolean()) {
                word = word.toUpperCase(Locale.ROOT);
            }
            if (index > 0) {
                sentence.append(random.nextBoolean() ? " " : "  ");
            }
            sentence.append(word);
            if (random.nextInt(4) == 0) {
                sentence.append(random.nextBoolean() ? ',' : '.');
            }
        }
        String payload = sentence.toString();
        return new GeneratedChallenge(payload, frequencies(payload));
    }

    @Override
    public Verdict judge(String expectedAnswer, String submittedAnswer) {
        if (submittedAnswer == null
                || !submittedAnswer.trim().matches("[a-z0-9]+=[1-9]\\d*(\\|[a-z0-9]+=[1-9]\\d*)*")) {
            return Verdict.FORMAT_ERROR;
        }
        return ExactTextJudge.compare(expectedAnswer, submittedAnswer);
    }

    static String frequencies(String value) {
        String normalized = value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9 ]", " ")
                .trim()
                .replaceAll(" +", " ");
        Map<String, Integer> counts = new TreeMap<>();
        if (!normalized.isBlank()) {
            for (String word : normalized.split(" ")) {
                counts.merge(word, 1, Integer::sum);
            }
        }
        return counts.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("|"));
    }
}
