package vn.edu.ptit.npoj.config;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.websocket")
public record WebSocketProperties(@DefaultValue("true") boolean enabled,
        @DefaultValue("ws://localhost:8080/api/judge/websocket") String publicUrl) {
    public WebSocketProperties {
        var uri = URI.create(publicUrl);
        if ((!"ws".equals(uri.getScheme()) && !"wss".equals(uri.getScheme())) || uri.getHost() == null
                || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
                || !"/api/judge/websocket".equals(uri.getPath())) {
            throw new IllegalArgumentException("Invalid WebSocket public URL");
        }
    }
}
