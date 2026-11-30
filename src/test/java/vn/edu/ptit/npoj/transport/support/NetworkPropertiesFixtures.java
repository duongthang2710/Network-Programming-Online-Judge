package vn.edu.ptit.npoj.transport.support;

import java.time.Duration;

import vn.edu.ptit.npoj.config.NetworkProperties;

public final class NetworkPropertiesFixtures {

    private NetworkPropertiesFixtures() {
    }

    public static NetworkProperties enabledOnEphemeralPorts() {
        return new NetworkProperties(
                true,
                "127.0.0.1",
                Duration.ofSeconds(2),
                Duration.ofMillis(50),
                100,
                4096,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                0
        );
    }
}
