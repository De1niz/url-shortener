package io.github.de1niz.shortener.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param baseUrl   the public address short links start with, e.g. {@code https://sho.rt}
 * @param rateLimit how many links one client may create
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(@NotBlank String baseUrl, @Valid RateLimit rateLimit) {

    /**
     * Token bucket settings: a client can create {@code capacity} links in a burst,
     * and gets {@code refillPerMinute} more every minute.
     */
    public record RateLimit(@Min(1) int capacity, @Min(1) int refillPerMinute) {
    }
}
