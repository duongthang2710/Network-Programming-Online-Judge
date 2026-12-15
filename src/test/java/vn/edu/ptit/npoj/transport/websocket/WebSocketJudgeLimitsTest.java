package vn.edu.ptit.npoj.transport.websocket;

import static org.mockito.Mockito.*;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.*;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.application.network.*;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class WebSocketJudgeLimitsTest {
    private final Clock clock = mock(Clock.class);
    private final NetworkJudge judge = mock(NetworkJudge.class);
    private final WebSocketJudgeHandler handler = new WebSocketJudgeHandler(judge, JsonMapper.builder().build(),
            new NetworkProperties(false, "127.0.0.1", Duration.ofSeconds(5), Duration.ofMillis(100),
                    1, 4096, 0, 0, 0, 0, 0, 0, 0, 0, 0), clock);

    @Test
    void enforcesCapacityAndReleasesItAfterDisconnect() throws Exception {
        var first = socket("first"); var rejected = socket("rejected"); var next = socket("next");
        handler.afterConnectionEstablished(first);
        handler.afterConnectionEstablished(rejected);
        verify(rejected).close(CloseStatus.SERVICE_OVERLOAD);
        handler.afterConnectionClosed(rejected, CloseStatus.SERVICE_OVERLOAD);
        handler.afterConnectionClosed(first, CloseStatus.NORMAL);
        handler.afterConnectionEstablished(next);
        verify(next, never()).close(any());
    }

    @Test
    void timesOutActiveAttemptsAndDoesNotFailThemAgainOnClose() throws Exception {
        var socket = socket("timeout"); UUID id = UUID.randomUUID();
        when(judge.begin("SV", "CODE", ProtocolType.WEBSOCKET))
                .thenReturn(new NetworkChallenge(id, null, "[1,2]", ProtocolType.WEBSOCKET));
        handler.afterConnectionEstablished(socket);
        handler.handleMessage(socket, new TextMessage("{\"type\":\"start\",\"studentCode\":\"SV\",\"qCode\":\"CODE\"}"));
        when(clock.millis()).thenReturn(6000L);
        handler.expireConnections();
        verify(judge).fail(id, Verdict.TIMEOUT, "WEBSOCKET_TIMEOUT");
        verify(socket).close(CloseStatus.POLICY_VIOLATION);
        handler.afterConnectionClosed(socket, CloseStatus.POLICY_VIOLATION);
        verify(judge, times(1)).fail(any(), any(), any());
    }

    @Test
    void closesAnOversizedSubmission() throws Exception {
        var socket = socket("oversize"); UUID id = UUID.randomUUID();
        when(judge.begin("SV", "CODE", ProtocolType.WEBSOCKET))
                .thenReturn(new NetworkChallenge(id, null, "[1,2]", ProtocolType.WEBSOCKET));
        handler.afterConnectionEstablished(socket);
        handler.handleMessage(socket, new TextMessage("{\"type\":\"start\",\"studentCode\":\"SV\",\"qCode\":\"CODE\"}"));
        handler.handleMessage(socket, new TextMessage("x".repeat(4097)));
        verify(judge).fail(id, Verdict.FORMAT_ERROR, "MESSAGE_TOO_LARGE");
        verify(judge, never()).submitTcp(any(), any(), any());
    }

    private WebSocketSession socket(String id) {
        var socket = mock(WebSocketSession.class); when(socket.getId()).thenReturn(id); when(socket.isOpen()).thenReturn(true); return socket;
    }
}
