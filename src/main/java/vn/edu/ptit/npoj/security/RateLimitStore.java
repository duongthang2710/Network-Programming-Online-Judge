package vn.edu.ptit.npoj.security;

public interface RateLimitStore {
    RateLimitDecision increment(String bucketKey, long windowStart, int limit);

    int deleteBefore(long windowStart);

    record RateLimitDecision(boolean allowed, int remaining) {}
}
