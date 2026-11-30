package vn.edu.ptit.npoj.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.remote")
public record RemoteProtocolProperties(
        boolean enabled,
        int rmiRegistryPort,
        int rmiObjectPort,
        int soapPort
) {
    public RemoteProtocolProperties {
        validate(rmiRegistryPort);
        validate(rmiObjectPort);
        validate(soapPort);
    }

    private static void validate(int port) {
        if (port < 0 || port > 65_535) throw new IllegalArgumentException("Remote protocol port is outside 0..65535");
    }
}
