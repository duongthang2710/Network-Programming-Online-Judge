package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class LegacyJnpCoverageTest {
    @Test
    void coversAll124AliasesWithTheExpectedProtocolDistribution() {
        List<QuestionHandler> staticHandlers = List.of(
                new Jnp953Handler(), new Jnp954Handler(), new Jnp963Handler());
        var catalog = new QuestionHandlerFamilyCatalog(List.of(
                new LegacySocketQuestionFamily(),
                new LegacyRmiQuestionFamily(),
                new LegacyWebServiceQuestionFamily(),
                new LegacyObjectQuestionFamily()));

        List<QuestionHandler> handlers = catalog.merge(staticHandlers);
        assertThat(handlers).hasSize(124);
        assertThat(handlers).allMatch(handler -> handler.alias().matches("JNP-\\d+"));
        assertThat(handlers.stream().map(QuestionHandler::alias).distinct()).hasSize(124);

        Map<ProtocolType, Long> counts = handlers.stream().collect(Collectors.groupingBy(
                QuestionHandler::protocolType, Collectors.counting()));
        assertThat(counts).containsExactlyInAnyOrderEntriesOf(Map.ofEntries(
                Map.entry(ProtocolType.MIXED, 3L),
                Map.entry(ProtocolType.RMI_BYTE, 10L),
                Map.entry(ProtocolType.RMI_CHARACTER, 10L),
                Map.entry(ProtocolType.RMI_DATA, 10L),
                Map.entry(ProtocolType.RMI_OBJECT, 8L),
                Map.entry(ProtocolType.TCP_BYTE_RAW, 7L),
                Map.entry(ProtocolType.TCP_CHARACTER, 8L),
                Map.entry(ProtocolType.TCP_DATA, 7L),
                Map.entry(ProtocolType.TCP_GZIP, 5L),
                Map.entry(ProtocolType.TCP_NIO, 5L),
                Map.entry(ProtocolType.TCP_OBJECT, 4L),
                Map.entry(ProtocolType.UDP_DATA, 9L),
                Map.entry(ProtocolType.UDP_OBJECT, 3L),
                Map.entry(ProtocolType.UDP_STRING, 5L),
                Map.entry(ProtocolType.WS_CHARACTER, 9L),
                Map.entry(ProtocolType.WS_DATA, 11L),
                Map.entry(ProtocolType.WS_OBJECT, 10L)));
    }
}
