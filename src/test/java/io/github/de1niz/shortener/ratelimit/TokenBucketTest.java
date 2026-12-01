package io.github.de1niz.shortener.ratelimit;

import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class TokenBucketTest {

    private final AtomicLong now = new AtomicLong();

    @Test
    void allowsABurstUpToCapacityThenRefuses() {
        TokenBucket bucket = new TokenBucket(3, 60, now::get);
        assertThat(bucket.tryConsume()).isTrue();
        assertThat(bucket.tryConsume()).isTrue();
        assertThat(bucket.tryConsume()).isTrue();
        assertThat(bucket.tryConsume()).isFalse();
    }

    @Test
    void refillsOverTime() {
        TokenBucket bucket = new TokenBucket(2, 60, now::get); // one token per second
        bucket.tryConsume();
        bucket.tryConsume();
        assertThat(bucket.tryConsume()).isFalse();
        assertThat(bucket.secondsUntilNextToken()).isEqualTo(1);

        now.addAndGet(TimeUnit.MILLISECONDS.toNanos(1_000));
        assertThat(bucket.tryConsume()).isTrue();
        assertThat(bucket.tryConsume()).isFalse();
    }

    @Test
    void neverHoldsMoreThanItsCapacity() {
        TokenBucket bucket = new TokenBucket(5, 60, now::get);
        now.addAndGet(TimeUnit.HOURS.toNanos(1));
        assertThat(bucket.available()).isEqualTo(5);
        assertThat(bucket.isFull()).isTrue();
    }

    @Test
    void reportsTheWaitForASlowRefill() {
        TokenBucket bucket = new TokenBucket(1, 2, now::get); // one token every 30 seconds
        bucket.tryConsume();
        assertThat(bucket.secondsUntilNextToken()).isEqualTo(30);
        now.addAndGet(TimeUnit.SECONDS.toNanos(20));
        assertThat(bucket.secondsUntilNextToken()).isEqualTo(10);
    }
}
