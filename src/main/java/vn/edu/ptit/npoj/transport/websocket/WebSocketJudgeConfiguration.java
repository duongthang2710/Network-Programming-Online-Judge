package vn.edu.ptit.npoj.transport.websocket;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration(proxyBeanMethods = false)
@EnableWebSocket
@ConditionalOnProperty(name = "app.websocket.enabled", havingValue = "true", matchIfMissing = true)
public class WebSocketJudgeConfiguration implements WebSocketConfigurer {
    private final WebSocketJudgeHandler handler;
    public WebSocketJudgeConfiguration(WebSocketJudgeHandler handler) { this.handler = handler; }
    @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Native programmatic clients send no Origin; browser clients must be same-origin.
        registry.addHandler(handler, "/api/judge/websocket");
    }
}
