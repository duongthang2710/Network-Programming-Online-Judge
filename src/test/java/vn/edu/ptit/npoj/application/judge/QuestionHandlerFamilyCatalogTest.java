package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class QuestionHandlerFamilyCatalogTest {
    @Test
    void mergesStaticAndGroupedHandlersInStableOrder() {
        QuestionHandler staticHandler = handler("Q1511", ProtocolType.TCP_BYTE_RAW);
        QuestionHandler groupedHandler = handler("Q1811", ProtocolType.TCP_BYTE_RAW);
        var family = family("tcp-byte", List.of(groupedHandler));

        assertThat(new QuestionHandlerFamilyCatalog(List.of(family)).merge(List.of(staticHandler)))
                .extracting(QuestionHandler::alias)
                .containsExactly("Q1511", "Q1811");
    }

    @Test
    void failsFastForDuplicateAliasAcrossRegistrationStyles() {
        QuestionHandler handler = handler("Q1511", ProtocolType.TCP_BYTE_RAW);
        var catalog = new QuestionHandlerFamilyCatalog(
                List.of(family("duplicate", List.of(handler))));

        assertThatThrownBy(() -> catalog.merge(List.of(handler)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Duplicate question handler alias Q1511");
    }

    private static QuestionHandlerFamily family(String name, List<QuestionHandler> handlers) {
        return new QuestionHandlerFamily() {
            @Override public String name() { return name; }
            @Override public List<QuestionHandler> handlers() { return handlers; }
        };
    }

    private static QuestionHandler handler(String alias, ProtocolType protocol) {
        return new DeclarativeQuestionHandler(alias, protocol,
                seed -> new GeneratedChallenge(Long.toString(seed), "1"),
                AnswerComparators.integer());
    }
}
