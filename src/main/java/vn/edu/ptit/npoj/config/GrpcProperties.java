package vn.edu.ptit.npoj.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.grpc")
public record GrpcProperties(boolean enabled, String bindAddress, int port, int maxInboundBytes) {
    public GrpcProperties {
        if (bindAddress == null || bindAddress.isBlank()) throw new IllegalArgumentException("gRPC bind address is required");
        if (port < 0 || port > 65_535) throw new IllegalArgumentException("gRPC port is outside 0..65535");
        if (maxInboundBytes < 1024) throw new IllegalArgumentException("gRPC inbound limit is too small");
    }
}
