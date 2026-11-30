package vn.edu.ptit.npoj.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.rest")
public record RestProtocolProperties(boolean enabled, int port) {
    public RestProtocolProperties {
        if (port < 0 || port > 65_535) throw new IllegalArgumentException("REST port is outside 0..65535");
    }
}
