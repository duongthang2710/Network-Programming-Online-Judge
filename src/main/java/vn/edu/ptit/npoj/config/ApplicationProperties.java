package vn.edu.ptit.npoj.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record ApplicationProperties(
        String name,
        String version,
        String publicHost,
        String ptitWsdlHost
) {
}

