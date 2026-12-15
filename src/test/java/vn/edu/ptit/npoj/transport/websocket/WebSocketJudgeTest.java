package vn.edu.ptit.npoj.transport.websocket;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.net.URI;
import java.net.http.*;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import vn.edu.ptit.npoj.application.network.*;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.websocket.enabled=true", "app.network.operation-timeout=30s"})
class WebSocketJudgeTest {
    @Autowired ServletWebServerApplicationContext app;
    @MockitoBean NetworkJudge judge;

    @Test
    void nativeClientAuthenticatesUsingQCodeAndSubmitsOnTheSameConnection() throws Exception {
        UUID attempt = UUID.randomUUID();
        when(judge.begin("B23DCCN001", "QCODE123", ProtocolType.WEBSOCKET))
                .thenReturn(new NetworkChallenge(attempt, null, "[1,2,3]", ProtocolType.WEBSOCKET));
        when(judge.submitTcp(attempt, "6", ProtocolType.WEBSOCKET)).thenReturn(Verdict.ACCEPTED);
        var listener = new Messages();
        try (var client = HttpClient.newHttpClient()) {
            WebSocket socket = client.newWebSocketBuilder().buildAsync(endpoint(), listener).get(5, TimeUnit.SECONDS);
            try {
                socket.sendText("{\"type\":\"submit\",\"answer\":6}", true).join();
                assertThat(listener.next()).contains("START_REQUIRED");
                socket.sendText("{\"type\":\"start\",\"studentCode\":\"B23DCCN001\",\"qCode\":\"QCODE123\"}", true).join();
                assertThat(listener.next()).contains("\"type\":\"challenge\"", "[1,2,3]").doesNotContain("expected");
                socket.sendText("{\"type\":\"start\",\"studentCode\":\"OTHER\",\"qCode\":\"OTHER\"}", true).join();
                assertThat(listener.next()).contains("ALREADY_STARTED");
                socket.sendText("{\"type\":\"submit\",\"attemptId\":\"untrusted\",\"answer\":6}", true).join();
                assertThat(listener.next()).contains("ACCEPTED", "\"status\":\"AC\"");
                verify(judge).submitTcp(attempt, "6", ProtocolType.WEBSOCKET);
                verify(judge, never()).fail(any(), any(), any());
                verify(judge, times(1)).begin(anyString(), anyString(), any());
            } finally { socket.abort(); }
        }
    }

    @Test
    void rejectsInvalidCredentialsWithoutCreatingAChallengeAndHandlesMalformedMessages() throws Exception {
        when(judge.begin("B23DCCN001", "INVALID", ProtocolType.WEBSOCKET))
                .thenThrow(new NetworkJudgeException("QCODE_INVALID", "Invalid credentials"));
        var listener = new Messages();
        try (var client = HttpClient.newHttpClient()) {
            var socket = client.newWebSocketBuilder().buildAsync(endpoint(), listener).get(5, TimeUnit.SECONDS);
            try {
                socket.sendText("not json", true).join(); assertThat(listener.next()).contains("INVALID_MESSAGE");
                socket.sendText("{\"type\":\"start\",\"studentCode\":\"B23DCCN001\",\"qCode\":\"INVALID\"}", true).join();
                assertThat(listener.next()).contains("QCODE_INVALID");
                verify(judge, never()).submitTcp(any(), any(), any());
            } finally { socket.abort(); }
        }
    }

    private URI endpoint() { return URI.create("ws://localhost:" + app.getWebServer().getPort() + "/api/judge/websocket"); }
    static class Messages implements WebSocket.Listener {
        final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        final StringBuilder fragments = new StringBuilder();
        @Override public void onOpen(WebSocket socket) { socket.request(1); }
        @Override public CompletionStage<?> onText(WebSocket socket, CharSequence text, boolean last) {
            fragments.append(text);
            if (last) { messages.add(fragments.toString()); fragments.setLength(0); }
            socket.request(1); return null;
        }
        String next() throws InterruptedException {
            String message = messages.poll(5, TimeUnit.SECONDS); assertThat(message).isNotNull(); return message;
        }
    }
}
