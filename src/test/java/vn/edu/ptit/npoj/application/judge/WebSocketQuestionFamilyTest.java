package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.domain.attempt.Verdict;

class WebSocketQuestionFamilyTest {
    @Test
    void everyWebSocketExerciseVariesInputAndJudgesAnIndependentlyComputedAnswer() {
        var json = JsonMapper.builder().build();
        for (var handler : new WebSocketQuestionFamily().handlers()) {
            assertThat(IntStream.range(1, 20).mapToObj(seed -> handler.generate(seed).payload()).distinct().count()).isGreaterThan(1);
            for (int seed = 1; seed < 20; seed++) {
                var challenge = handler.generate(seed); var data = json.readTree(challenge.payload());
                String answer = switch (handler.alias()) {
                    case "Q2901" -> { long sum = 0; for (var value : data) sum += value.asLong(); yield Long.toString(sum); }
                    case "Q2902" -> new StringBuilder(data.asString()).reverse().toString();
                    case "Q2903" -> Integer.toString(data.get("quantity").asInt() * data.get("unitPrice").asInt());
                    default -> throw new AssertionError();
                };
                assertThat(handler.judge(challenge.expectedAnswer(), answer)).isEqualTo(Verdict.ACCEPTED);
                assertThat(handler.judge(challenge.expectedAnswer(), "incorrect")).isNotEqualTo(Verdict.ACCEPTED);
            }
        }
    }
}
