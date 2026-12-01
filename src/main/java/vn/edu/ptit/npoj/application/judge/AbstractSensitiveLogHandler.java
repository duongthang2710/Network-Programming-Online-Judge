package vn.edu.ptit.npoj.application.judge;

import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import vn.edu.ptit.npoj.application.judge.algorithm.TextAlgorithms;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

abstract class AbstractSensitiveLogHandler implements QuestionHandler {
    private final String alias;
    private final ProtocolType protocolType;

    AbstractSensitiveLogHandler(String alias, ProtocolType protocolType) {
        this.alias = alias;
        this.protocolType = protocolType;
    }

    public String alias() { return alias; }
    public ProtocolType protocolType() { return protocolType; }

    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        String payload = IntStream.range(0, random.nextInt(1, 5)).mapToObj(index ->
                (index % 3 == 0 ? "ERROR" : index % 3 == 1 ? "WARN" : "INFO")
                        + " user=user" + random.nextInt(100)
                        + " email=user" + random.nextInt(100) + "@example.com"
                        + " phone=0" + random.nextInt(100_000_000, 1_000_000_000)
                        + " token=" + Long.toUnsignedString(random.nextLong(), 36)
                        + " action=payment")
                .collect(Collectors.joining("||"));
        return new GeneratedChallenge(payload, TextAlgorithms.maskNetworkLabSensitive(payload));
    }

    public Verdict judge(String expected, String submitted) {
        if (submitted == null || submitted.isBlank()) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expected, submitted);
    }
}
