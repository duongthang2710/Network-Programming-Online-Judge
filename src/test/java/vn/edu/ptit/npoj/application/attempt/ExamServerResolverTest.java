package vn.edu.ptit.npoj.application.attempt;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.config.ApplicationProperties;
import vn.edu.ptit.npoj.config.GrpcProperties;
import vn.edu.ptit.npoj.config.MixedProtocolProperties;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.config.RemoteProtocolProperties;
import vn.edu.ptit.npoj.config.RestProtocolProperties;
import vn.edu.ptit.npoj.config.WebSocketProperties;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class ExamServerResolverTest {

    private final ExamServerResolver resolver = new ExamServerResolver(
            new ApplicationProperties("NPOJ", "test", "judge.local", "36.50.135.242"),
            new NetworkProperties(false, "0.0.0.0", Duration.ofSeconds(5),
                    Duration.ofMillis(100), 20, 4096,
                    2206, 2207, 2208, 2209, 2210, 2211, 2207, 2208, 2209),
            new RemoteProtocolProperties(false, 1099, 1098, 2221),
            new RestProtocolProperties(false, 2230),
            new GrpcProperties(false, "0.0.0.0", 2240, 65536),
            new MixedProtocolProperties(2250, 2251),
            new WebSocketProperties(true, "wss://judge.local/api/judge/websocket")
    );

    @Test
    void routesAllPtitWsQuestionsToTheLocalCompatibilityEndpoints() {
        for (var protocol : java.util.List.of(ProtocolType.WS_DATA, ProtocolType.WS_CHARACTER, ProtocolType.WS_OBJECT)) {
            var server = resolver.resolve(protocol);
            assertThat(server.host()).isEqualTo("judge.local");
            assertThat(server.port()).isEqualTo(2221);
            assertThat(server.endpoint()).startsWith("http://judge.local:2221/WS/").endsWith("?wsdl");
            assertThat(server.external()).isFalse();
        }
        assertThat(resolver.resolve(ProtocolType.WEBSOCKET).endpoint()).isEqualTo("wss://judge.local/api/judge/websocket");
    }

    @Test
    void keepsSoapQuestionsOnTheLocalJudge() {
        var server = resolver.resolve(ProtocolType.SOAP_OBJECT);

        assertThat(server.endpoint()).isEqualTo("http://judge.local:2221/ObjectService?wsdl");
        assertThat(server.external()).isFalse();
    }
}
