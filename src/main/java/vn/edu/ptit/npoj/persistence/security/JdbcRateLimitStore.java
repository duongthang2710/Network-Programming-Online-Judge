package vn.edu.ptit.npoj.persistence.security;

import java.util.Map;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.security.RateLimitStore;

@Repository
public class JdbcRateLimitStore implements RateLimitStore {
    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcRateLimitStore(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public RateLimitDecision increment(String bucketKey, long windowStart, int limit) {
        Integer count = jdbcTemplate.queryForObject(
                """
                INSERT INTO api_rate_limit_bucket (bucket_key, window_start, request_count)
                VALUES (:bucketKey, :windowStart, 1)
                ON CONFLICT (bucket_key, window_start)
                DO UPDATE SET request_count = api_rate_limit_bucket.request_count + 1
                RETURNING request_count
                """,
                Map.of("bucketKey", bucketKey, "windowStart", windowStart),
                Integer.class
        );
        int current = count == null ? limit + 1 : count;
        return new RateLimitDecision(current <= limit, Math.max(0, limit - current));
    }

    @Override
    public int deleteBefore(long windowStart) {
        return jdbcTemplate.update(
                "DELETE FROM api_rate_limit_bucket WHERE window_start < :windowStart",
                Map.of("windowStart", windowStart)
        );
    }
}
