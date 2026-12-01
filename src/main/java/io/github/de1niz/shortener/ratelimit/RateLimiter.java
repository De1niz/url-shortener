package io.github.de1niz.shortener.ratelimit;

import io.github.de1niz.shortener.config.AppProperties;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** One token bucket per client, kept in memory. */
@Component
public class RateLimiter {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final AppProperties.RateLimit settings;

    public RateLimiter(AppProperties properties) {
        this.settings = properties.rateLimit();
    }

    public TokenBucket bucketFor(String client) {
        if (buckets.size() > CLEANUP_THRESHOLD) {
            // A full bucket belongs to a client that has been quiet; it is safe to forget it.
            buckets.values().removeIf(TokenBucket::isFull);
        }
        return buckets.computeIfAbsent(client,
                key -> new TokenBucket(settings.capacity(), settings.refillPerMinute(), System::nanoTime));
    }
}
