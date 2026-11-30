package vn.edu.ptit.npoj.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.network")
public record NetworkProperties(
        boolean enabled,
        String bindAddress,
        Duration operationTimeout,
        Duration rawIdleTimeout,
        int maxConnections,
        int maxInboundBytes,
        int tcpRawPort,
        int tcpDataPort,
        int tcpCharacterPort,
        int tcpObjectPort,
        int tcpGzipPort,
        int tcpNioPort,
        int udpDataPort,
        int udpStringPort,
        int udpObjectPort
) {
    public NetworkProperties {
        if (bindAddress == null || bindAddress.isBlank()) {
            throw new IllegalArgumentException("app.network.bind-address is required");
        }
        requirePositive(operationTimeout, "operation-timeout");
        requirePositive(rawIdleTimeout, "raw-idle-timeout");
        if (maxConnections < 1 || maxInboundBytes < 64) {
            throw new IllegalArgumentException("Network limits must be positive");
        }
        validatePort(tcpRawPort);
        validatePort(tcpDataPort);
        validatePort(tcpCharacterPort);
        validatePort(tcpObjectPort);
        validatePort(tcpGzipPort);
        validatePort(tcpNioPort);
        validatePort(udpDataPort);
        validatePort(udpStringPort);
        validatePort(udpObjectPort);
    }

    private static void requirePositive(Duration value, String property) {
        if (value == null || value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException("app.network." + property + " must be positive");
        }
    }

    private static void validatePort(int port) {
        if (port < 0 || port > 65_535) {
            throw new IllegalArgumentException("Network port is outside 0..65535");
        }
    }
}
