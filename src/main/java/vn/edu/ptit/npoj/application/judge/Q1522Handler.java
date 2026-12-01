package vn.edu.ptit.npoj.application.judge;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Locale;
import java.util.SplittableRandom;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.tcp.TcpDataServer;

@Component
public class Q1522Handler implements QuestionHandler {
    public String alias() { return "Q1522"; }
    public ProtocolType protocolType() { return ProtocolType.TCP_DATA; }

    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        double[] values = random.doubles(random.nextInt(8, 21), 1, 100)
                .map(value -> BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue())
                .toArray();
        String csv = Arrays.stream(values).mapToObj(value -> String.format(Locale.ROOT, "%.2f", value))
                .collect(java.util.stream.Collectors.joining(","));
        double average = Arrays.stream(values).average().orElseThrow();
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        double p95 = sorted[(int) Math.ceil(sorted.length * 0.95) - 1];
        long above = Arrays.stream(values).filter(value -> value > average).count();
        String expected = String.format(Locale.ROOT, "%.2f;%.2f;%d", average, p95, above);
        return new GeneratedChallenge(TcpDataServer.DOUBLE_PAYLOAD_PREFIX + csv, expected);
    }

    public Verdict judge(String expected, String submitted) {
        if (submitted == null || !submitted.trim().matches("-?\\d+\\.\\d{2};-?\\d+\\.\\d{2};\\d+")) {
            return Verdict.FORMAT_ERROR;
        }
        return ExactTextJudge.compare(expected, submitted);
    }
}
