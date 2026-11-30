package vn.edu.ptit.npoj.application.judge;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q2051Handler implements QuestionHandler {
    public static final String SEPARATOR = "\u001f";
    public String alias() { return "Q2051"; }
    public ProtocolType protocolType() { return ProtocolType.REST_HEADER; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        String data = IntStream.range(0, 10).map(i -> random.nextInt(1_000, 10_000)).mapToObj(Integer::toString).collect(Collectors.joining(","));
        try {
            String checksum = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data.getBytes(StandardCharsets.UTF_8)));
            return new GeneratedChallenge(checksum + SEPARATOR + data, checksum);
        } catch (java.security.NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
    public Verdict judge(String expected, String submitted) {
        if (submitted == null || !submitted.matches("[0-9a-f]{64}")) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expected, submitted);
    }
}
