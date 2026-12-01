package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

class ModernGrpcQuestionFamilyTest {
    private final List<QuestionHandler> handlers = List.copyOf(new ModernGrpcQuestionFamily().handlers());
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void registersMissingTypedGrpcAliases() {
        assertThat(handlers).extracting(QuestionHandler::alias)
                .containsExactly("Q2112", "Q2113", "Q2122", "Q2123", "Q2132");
    }

    @Test
    void generatesDeterministicTypedPayloadsAcrossSeeds() {
        for (QuestionHandler handler : handlers) {
            for (long seed = 0; seed < 300; seed++) {
                var challenge = handler.generate(seed);
                assertThat(handler.generate(seed)).as(handler.alias()).isEqualTo(challenge);
                assertThat(jsonMapper.readTree(challenge.payload())).as(handler.alias()).isNotNull();
                assertThat(handler.judge(challenge.expectedAnswer(), challenge.expectedAnswer()))
                        .as(handler.alias()).isEqualTo(Verdict.ACCEPTED);
            }
        }
    }
}
