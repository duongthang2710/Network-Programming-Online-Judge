package vn.edu.ptit.npoj.transport.websocket;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.application.network.*;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class WebSocketJudgeHandler extends TextWebSocketHandler {
    private static final class Connection {
        final WebSocketSession socket;
        final long deadline;
        NetworkChallenge challenge;
        boolean finished;
        int messages;
        Connection(WebSocketSession socket, long deadline) { this.socket = socket; this.deadline = deadline; }
    }
    private final Map<String, Connection> connections = new ConcurrentHashMap<>();
    private final NetworkJudge judge;
    private final JsonMapper json;
    private final NetworkProperties limits;
    private final Clock clock;
    private final Semaphore capacity;

    public WebSocketJudgeHandler(NetworkJudge judge, JsonMapper json, NetworkProperties limits, Clock clock) {
        this.judge = judge; this.json = json; this.limits = limits; this.clock = clock;
        this.capacity = new Semaphore(limits.maxConnections());
    }

    @Override public void afterConnectionEstablished(WebSocketSession socket) throws Exception {
        if (!capacity.tryAcquire()) { socket.close(CloseStatus.SERVICE_OVERLOAD); return; }
        socket.setTextMessageSizeLimit(limits.maxInboundBytes());
        socket.setBinaryMessageSizeLimit(limits.maxInboundBytes());
        connections.put(socket.getId(), new Connection(socket, clock.millis() + limits.operationTimeout().toMillis()));
    }

    @Override protected void handleTextMessage(WebSocketSession socket, TextMessage message) throws Exception {
        Connection connection = connections.get(socket.getId());
        if (connection == null) return;
        synchronized (connection) {
            if (connection.finished) { error(socket, "ALREADY_SUBMITTED"); return; }
            if (++connection.messages > 16) { close(connection, Verdict.FORMAT_ERROR, "TOO_MANY_MESSAGES"); return; }
            if (clock.millis() >= connection.deadline) { close(connection, Verdict.TIMEOUT, "WEBSOCKET_TIMEOUT"); return; }
            if (message.asBytes().length > limits.maxInboundBytes()) { close(connection, Verdict.FORMAT_ERROR, "MESSAGE_TOO_LARGE"); return; }
            try {
                JsonNode request = json.readTree(message.getPayload());
                String type = required(request, "type");
                if (type.equals("start")) {
                    if (connection.challenge != null) { error(socket, "ALREADY_STARTED"); return; }
                    connection.challenge = judge.begin(required(request, "studentCode"), required(request, "qCode"), ProtocolType.WEBSOCKET);
                    socket.sendMessage(new TextMessage(json.writeValueAsString(Map.of("type", "challenge",
                            "data", json.readTree(connection.challenge.payload()), "timeLimitMs", Math.max(0, connection.deadline - clock.millis())))));
                } else if (type.equals("submit")) {
                    if (connection.challenge == null) { error(socket, "START_REQUIRED"); return; }
                    JsonNode answer = request.get("answer");
                    if (answer == null || answer.isNull()) throw new IllegalArgumentException("Missing answer");
                    String submitted = answer.isTextual() ? answer.asString() : json.writeValueAsString(answer);
                    Verdict verdict = judge.submitTcp(connection.challenge.attemptId(), submitted, ProtocolType.WEBSOCKET);
                    connection.finished = true;
                    socket.sendMessage(new TextMessage(json.writeValueAsString(Map.of("type", "verdict", "verdict", verdict.name(),
                            "status", verdict == Verdict.ACCEPTED ? "AC" : "WA"))));
                    socket.close(CloseStatus.NORMAL);
                } else error(socket, "UNKNOWN_MESSAGE_TYPE");
            } catch (NetworkJudgeException exception) { error(socket, exception.code()); }
            catch (IllegalArgumentException | tools.jackson.core.JacksonException exception) { error(socket, "INVALID_MESSAGE"); }
        }
    }

    private String required(JsonNode node, String field) {
        if (node == null || !node.isObject() || !node.has(field) || !node.get(field).isTextual() || node.get(field).asString().isBlank())
            throw new IllegalArgumentException("Missing " + field);
        return node.get(field).asString();
    }
    private void error(WebSocketSession socket, String code) throws Exception {
        socket.sendMessage(new TextMessage(json.writeValueAsString(Map.of("type", "error", "code", code))));
    }
    private void close(Connection connection, Verdict verdict, String code) throws Exception {
        if (!connection.finished) {
            connection.finished = true;
            if (connection.challenge != null) judge.fail(connection.challenge.attemptId(), verdict, code);
        }
        if (connection.socket.isOpen()) connection.socket.close(CloseStatus.POLICY_VIOLATION);
    }
    @Override public void afterConnectionClosed(WebSocketSession socket, CloseStatus status) throws Exception {
        Connection connection = connections.remove(socket.getId());
        if (connection != null) {
            capacity.release();
            synchronized (connection) { close(connection, Verdict.FORMAT_ERROR, "WEBSOCKET_DISCONNECTED"); }
        }
    }
    @Override public void handleTransportError(WebSocketSession socket, Throwable exception) throws Exception {
        var connection = connections.get(socket.getId());
        if (connection != null) synchronized (connection) { close(connection, Verdict.FORMAT_ERROR, "WEBSOCKET_TRANSPORT_ERROR"); }
    }
    @Scheduled(fixedDelay = 1000)
    public void expireConnections() {
        for (Connection connection : connections.values()) synchronized (connection) {
            if (clock.millis() >= connection.deadline) {
                try { close(connection, Verdict.TIMEOUT, "WEBSOCKET_TIMEOUT"); }
                catch (Exception ignored) { /* the close callback releases capacity */ }
            }
        }
    }
}
