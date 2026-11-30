package vn.edu.ptit.npoj.config;
import org.springframework.boot.context.properties.ConfigurationProperties;
@ConfigurationProperties("app.mixed")
public record MixedProtocolProperties(int udpPort, int tcpPort) {
    public MixedProtocolProperties { if (udpPort < 0 || udpPort > 65535 || tcpPort < 0 || tcpPort > 65535) throw new IllegalArgumentException("Mixed port is invalid"); }
}
