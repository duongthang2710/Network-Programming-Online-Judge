package vn.edu.ptit.npoj.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import vn.edu.ptit.npoj.config.RateLimitProperties;

class ApiRateLimitFilterTest {
    private static final Instant NOW = Instant.parse("2026-12-03T00:00:00Z");

    @Test
    void limitsAuthenticationRequestsPerClientAddress() throws Exception {
        var writer = mock(SecurityErrorWriter.class);
        var metrics = new SimpleMeterRegistry();
        var filter = new ApiRateLimitFilter(
                new RateLimitProperties(true, 2, 10, 10, Duration.ofMinutes(5)),
                writer,
                metrics,
                Clock.fixed(NOW, ZoneOffset.UTC),
                new InMemoryRateLimitStore()
        );
        var chain = mock(jakarta.servlet.FilterChain.class);

        for (int index = 0; index < 3; index++) {
            var request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            request.setRemoteAddr("203.0.113.10");
            filter.doFilter(request, new MockHttpServletResponse(), chain);
        }

        verify(chain, times(2)).doFilter(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()
        );
        verify(writer).write(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.eq(429),
                org.mockito.ArgumentMatchers.eq("RATE_LIMIT_EXCEEDED"),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq("/api/v1/auth/login")
        );
        assertThat(metrics.counter("npoj.http.rate_limited", "group", "auth").count())
                .isEqualTo(1);
    }

    @Test
    void trustsForwardedAddressOnlyFromPrivateProxy() throws Exception {
        var writer = mock(SecurityErrorWriter.class);
        var store = new InMemoryRateLimitStore();
        var filter = new ApiRateLimitFilter(
                new RateLimitProperties(true, 1, 10, 10, Duration.ofMinutes(5)),
                writer,
                new SimpleMeterRegistry(),
                Clock.fixed(NOW, ZoneOffset.UTC),
                store
        );
        var chain = mock(jakarta.servlet.FilterChain.class);

        var first = request("172.20.0.2", "198.51.100.1");
        var second = request("172.20.0.2", "198.51.100.2");
        filter.doFilter(first, new MockHttpServletResponse(), chain);
        filter.doFilter(second, new MockHttpServletResponse(), chain);

        verify(chain, times(2)).doFilter(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()
        );
        assertThat(store.bucketCount()).isEqualTo(2);
    }

    private MockHttpServletRequest request(String remoteAddress, String forwardedAddress) {
        var request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.setRemoteAddr(remoteAddress);
        request.addHeader("X-Forwarded-For", forwardedAddress);
        return request;
    }

    private static final class InMemoryRateLimitStore implements RateLimitStore {
        private final Map<String, Integer> buckets = new HashMap<>();

        @Override
        public RateLimitDecision increment(String bucketKey, long windowStart, int limit) {
            String key = bucketKey + ':' + windowStart;
            int count = buckets.merge(key, 1, Integer::sum);
            return new RateLimitDecision(count <= limit, Math.max(0, limit - count));
        }

        @Override
        public int deleteBefore(long windowStart) {
            int previous = buckets.size();
            buckets.keySet().removeIf(key -> Long.parseLong(
                    key.substring(key.lastIndexOf(':') + 1)
            ) < windowStart);
            return previous - buckets.size();
        }

        int bucketCount() {
            return buckets.size();
        }
    }
}
