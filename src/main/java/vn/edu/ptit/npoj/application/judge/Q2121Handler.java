package vn.edu.ptit.npoj.application.judge;

import java.util.Arrays;
import java.util.Comparator;
import java.util.SplittableRandom;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q2121Handler implements QuestionHandler {
    public String alias() { return "Q2121"; }
    public ProtocolType protocolType() { return ProtocolType.GRPC_CHARACTER; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        String[] words = java.util.stream.IntStream.range(0, random.nextInt(6, 14)).mapToObj(i -> (i % 2 == 0 ? "Word" : "word") + random.nextInt(10, 100)).toArray(String[]::new);
        String[] sorted = words.clone();
        Arrays.sort(sorted, Comparator.comparing((String word) -> word.toLowerCase(java.util.Locale.ROOT))
                .thenComparing(Comparator.naturalOrder()));
        return new GeneratedChallenge(String.join(",", words), String.join(",", sorted));
    }
    public Verdict judge(String expected, String submitted) {
        if (submitted == null || submitted.isBlank()) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expected, submitted);
    }
}
