package vn.edu.ptit.npoj.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.login-monitor")
public record LoginMonitorProperties(@DefaultValue("true") boolean enabled,
        @DefaultValue("15m") Duration recentWindow, @DefaultValue("1m") Duration updateInterval,
        @DefaultValue("90d") Duration historyRetention,
        @DefaultValue({"127.0.0.0/8", "::1/128", "172.16.0.0/12"}) List<String> trustedProxyCidrs) {
    public LoginMonitorProperties {
        if (recentWindow == null || recentWindow.isNegative() || recentWindow.isZero()
                || updateInterval == null || updateInterval.isNegative() || updateInterval.isZero()
                || historyRetention == null || historyRetention.compareTo(Duration.ofDays(1)) < 0)
            throw new IllegalArgumentException("Invalid login monitor durations");
        trustedProxyCidrs = List.copyOf(trustedProxyCidrs);
    }
}
