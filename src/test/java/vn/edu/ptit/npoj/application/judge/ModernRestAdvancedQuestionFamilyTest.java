package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.application.judge.algorithm.CryptoAlgorithms;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

class ModernRestAdvancedQuestionFamilyTest {
    private final List<QuestionHandler> handlers = List.copyOf(new ModernRestAdvancedQuestionFamily().handlers());
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void registersAllAdvancedRestAliases() {
        assertThat(handlers).extracting(QuestionHandler::alias).containsExactly(
                "Q2141", "Q2142", "Q2143", "Q2144",
                "Q2151", "Q2152", "Q2153", "Q2154",
                "Q2161", "Q2162", "Q2163", "Q2164",
                "Q2171", "Q2172", "Q2173", "Q2174",
                "Q2181", "Q2182", "Q2183", "Q2184",
                "Q2191", "Q2192", "Q2193", "Q2194");
    }

    @Test
    void generatesValidJsonDeterministicallyAcrossSeeds() {
        for (QuestionHandler handler : handlers) {
            for (long seed = 0; seed < 300; seed++) {
                var challenge = handler.generate(seed);
                assertThat(handler.generate(seed)).as(handler.alias()).isEqualTo(challenge);
                String payload = challenge.payload().startsWith("JSON:")
                        ? challenge.payload().substring("JSON:".length()) : challenge.payload();
                assertThat(jsonMapper.readTree(payload)).as(handler.alias()).isNotNull();
                if (!handler.alias().equals("Q2182")) {
                    assertThat(handler.judge(challenge.expectedAnswer(), challenge.expectedAnswer()))
                            .as(handler.alias()).isEqualTo(Verdict.ACCEPTED);
                }
            }
        }
    }

    @Test
    void advancedHmacBindsSignatureToStudentCode() {
        QuestionHandler handler = handlers.stream().filter(value -> value.alias().equals("Q2182")).findFirst().orElseThrow();
        var challenge = handler.generate(2182);
        String[] fields = challenge.expectedAnswer().split("\\|", 3);
        String studentCode = "B21DCCN001";
        String signature = CryptoAlgorithms.hmacSha256Hex(
                fields[0], fields[1] + ":" + fields[2] + ":" + studentCode);
        assertThat(handler.judge(challenge.expectedAnswer(), signature + "|" + studentCode))
                .isEqualTo(Verdict.ACCEPTED);
    }
}
