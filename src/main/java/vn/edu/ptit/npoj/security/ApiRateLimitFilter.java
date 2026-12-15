package vn.edu.ptit.npoj.security;

import java.io.IOException;
import java.time.Clock;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.edu.ptit.npoj.config.RateLimitProperties;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class ApiRateLimitFilter extends OncePerRequestFilter {
    private static final Logger LOGGER = LoggerFactory.getLogger(ApiRateLimitFilter.class);
    private final RateLimitProperties properties;
    private final SecurityErrorWriter errorWriter;
    private final MeterRegistry meterRegistry;
    private final Clock clock;
    private final RateLimitStore rateLimitStore;

    public ApiRateLimitFilter(
            RateLimitProperties properties,
            SecurityErrorWriter errorWriter,
            MeterRegistry meterRegistry,
            Clock clock,
            RateLimitStore rateLimitStore
    ) {
        this.properties = properties;
        this.errorWriter = errorWriter;
        this.meterRegistry = meterRegistry;
        this.clock = clock;
        this.rateLimitStore = rateLimitStore;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !properties.enabled() || group(request.getRequestURI()) == null;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String group = group(request.getRequestURI());
        int limit = limit(group);
        long minute = Math.floorDiv(clock.instant().getEpochSecond(), 60);
        String key = group + ':' + clientAddress(request);
        RateLimitStore.RateLimitDecision decision;
        try {
            decision = rateLimitStore.increment(key, minute, limit);
        } catch (DataAccessException exception) {
            meterRegistry.counter("npoj.http.rate_limit_store_errors").increment();
            LOGGER.error("Rate-limit store is unavailable requestId={}",
                    vn.edu.ptit.npoj.observability.RequestCorrelationFilter.currentRequestId());
            errorWriter.write(
                    response,
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "RATE_LIMIT_UNAVAILABLE",
                    "Request protection is temporarily unavailable",
                    request.getRequestURI()
            );
            return;
        }

        response.setHeader("X-RateLimit-Limit", Integer.toString(limit));
        response.setHeader("X-RateLimit-Remaining", Integer.toString(decision.remaining()));
        response.setHeader("X-RateLimit-Reset", Long.toString((minute + 1) * 60));
        if (!decision.allowed()) {
            response.setHeader("Retry-After", Long.toString(60 - Math.floorMod(
                    clock.instant().getEpochSecond(), 60
            )));
            meterRegistry.counter("npoj.http.rate_limited", "group", group).increment();
            errorWriter.write(
                    response,
                    429,
                    "RATE_LIMIT_EXCEEDED",
                    "Too many requests; retry after the indicated delay",
                    request.getRequestURI()
            );
            return;
        }
        filterChain.doFilter(request, response);
    }

    @Scheduled(fixedDelayString = "${app.rate-limit.cleanup-interval:PT5M}")
    void cleanup() {
        if (!properties.enabled()) return;
        long currentMinute = Math.floorDiv(clock.instant().getEpochSecond(), 60);
        try {
            rateLimitStore.deleteBefore(currentMinute - 1);
        } catch (DataAccessException exception) {
            LOGGER.warn("Unable to remove expired rate-limit buckets");
        }
    }

    private String group(String path) {
        if (path == null) return null;
        if (path.equals("/actuator/health") || path.startsWith("/actuator/health/")) return null;
        if (path.equals("/api/v1/auth/login") || path.equals("/api/v1/auth/register")
                || path.equals("/api/v1/auth/csrf")) return "auth";
        if (path.startsWith("/api/rest/") || path.equals("/api/judge/websocket")) return "judge";
        if (path.startsWith("/api/") || path.startsWith("/actuator/")) return "api";
        return null;
    }

    private int limit(String group) {
        return switch (group) {
            case "auth" -> properties.authPerMinute();
            case "judge" -> properties.judgePerMinute();
            default -> properties.apiPerMinute();
        };
    }

    private String clientAddress(HttpServletRequest request) {
        String remote = normalizeAddress(request.getRemoteAddr());
        if (!trustedProxy(remote)) return remote;
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded == null || forwarded.isBlank()) return remote;
        String first = forwarded.split(",", 2)[0].trim();
        return first.matches("[0-9A-Fa-f:.]{3,64}") ? first : remote;
    }

    private String normalizeAddress(String address) {
        return address == null || address.isBlank() ? "unknown" : address;
    }

    private boolean trustedProxy(String address) {
        if (address.equals("::1") || address.equals("0:0:0:0:0:0:0:1")) return true;
        if (address.startsWith("127.") || address.startsWith("10.")
                || address.startsWith("192.168.")) return true;
        if (!address.startsWith("172.")) return false;
        String[] fields = address.split("\\.");
        if (fields.length < 2) return false;
        try {
            int second = Integer.parseInt(fields[1]);
            return second >= 16 && second <= 31;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

}
