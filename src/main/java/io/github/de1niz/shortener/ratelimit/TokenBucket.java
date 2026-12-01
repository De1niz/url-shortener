package io.github.de1niz.shortener.ratelimit;

import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * A token bucket: it holds up to {@code capacity} tokens and refills continuously at a fixed rate.
 * Each request takes one token; with none left, the request is refused until the bucket refills.
 * This allows short bursts while capping the long-run rate.
 */
public final class TokenBucket {

    private final int capacity;
    private final double tokensPerNano;
    private final LongSupplier nanoTime;

    private double tokens;
    private long lastRefill;

    public TokenBucket(int capacity, int refillPerMinute, LongSupplier nanoTime) {
        if (capacity < 1 || refillPerMinute < 1) {
            throw new IllegalArgumentException("capacity and refillPerMinute must be at least 1");
        }
        this.capacity = capacity;
        this.tokensPerNano = refillPerMinute / (double) TimeUnit.MINUTES.toNanos(1);
        this.nanoTime = nanoTime;
        this.tokens = capacity;
        this.lastRefill = nanoTime.getAsLong();
    }

    /** Takes a token if one is available. */
    public synchronized boolean tryConsume() {
        refill();
        if (tokens >= 1) {
            tokens -= 1;
            return true;
        }
        return false;
    }

    /** Whole tokens left right now. */
    public synchronized int available() {
        refill();
        return (int) Math.floor(tokens);
    }

    /** Seconds until the next token, rounded up; 0 if one is available now. */
    public synchronized long secondsUntilNextToken() {
        refill();
        if (tokens >= 1) {
            return 0;
        }
        double nanos = (1 - tokens) / tokensPerNano;
        return (long) Math.ceil(nanos / TimeUnit.SECONDS.toNanos(1));
    }

    /** True when the bucket is full, meaning the client has been idle long enough to forget it. */
    public synchronized boolean isFull() {
        refill();
        return tokens >= capacity;
    }

    private void refill() {
        long now = nanoTime.getAsLong();
        tokens = Math.min(capacity, tokens + (now - lastRefill) * tokensPerNano);
        lastRefill = now;
    }
}
