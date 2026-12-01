package io.github.de1niz.shortener.link;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

public final class LinkDtos {

    private LinkDtos() {
    }

    public record CreateLinkRequest(
            @Schema(example = "https://github.com/De1niz") @NotBlank @Size(max = 2048) String url,
            @Schema(example = "my-github", description = "Optional custom code: 3–30 letters, digits, - or _")
            @Pattern(regexp = "[A-Za-z0-9_-]{3,30}", message = "must be 3-30 letters, digits, - or _") String alias,
            @Schema(example = "30", description = "Optional lifetime in days (1-365)")
            @Min(1) @Max(365) Integer expiresInDays) {
    }

    public record LinkResponse(String code, String shortUrl, String targetUrl, Instant createdAt, Instant expiresAt) {
    }

    public record LinkStats(
            String code,
            String targetUrl,
            Instant createdAt,
            Instant expiresAt,
            long totalClicks,
            List<DailyClicks> last7Days,
            List<ReferrerClicks> topReferrers) {
    }

    /**
     * What the redirect needs, kept small and serializable so it can be cached in Redis.
     */
    public record Target(Long linkId, String url, Instant expiresAt) implements Serializable {
    }
}
