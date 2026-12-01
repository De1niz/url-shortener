package io.github.de1niz.shortener.link;

import io.github.de1niz.shortener.common.ConflictException;
import io.github.de1niz.shortener.common.GoneException;
import io.github.de1niz.shortener.common.NotFoundException;
import io.github.de1niz.shortener.config.AppProperties;
import io.github.de1niz.shortener.link.LinkDtos.CreateLinkRequest;
import io.github.de1niz.shortener.link.LinkDtos.LinkResponse;
import io.github.de1niz.shortener.link.LinkDtos.LinkStats;
import io.github.de1niz.shortener.link.LinkDtos.Target;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Set;

@Service
public class LinkService {

    public static final String CACHE = "link-targets";
    private static final int MAX_ATTEMPTS = 5;
    /** Codes that would clash with the API's own paths. */
    private static final Set<String> RESERVED = Set.of("api", "actuator", "swagger-ui", "v3", "error");

    private final LinkRepository links;
    private final ClickEventRepository clicks;
    private final CodeGenerator codes;
    private final AppProperties properties;
    private final Clock clock;

    public LinkService(LinkRepository links, ClickEventRepository clicks, CodeGenerator codes,
                       AppProperties properties, Clock clock) {
        this.links = links;
        this.clicks = clicks;
        this.codes = codes;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public LinkResponse create(CreateLinkRequest request) {
        String url = UrlValidator.normalize(request.url());
        Instant now = clock.instant();
        Instant expiresAt = request.expiresInDays() == null
                ? null
                : now.plus(request.expiresInDays(), ChronoUnit.DAYS);

        String code;
        if (request.alias() != null && !request.alias().isBlank()) {
            code = request.alias();
            if (RESERVED.contains(code.toLowerCase(Locale.ROOT))) {
                throw new ConflictException("The alias '" + code + "' is reserved");
            }
            if (links.existsByCode(code)) {
                throw new ConflictException("The alias '" + code + "' is already taken");
            }
        } else {
            code = uniqueRandomCode();
        }
        Link link = links.save(new Link(code, url, now, expiresAt));
        return toResponse(link);
    }

    /**
     * Looks up where a code points. The result is cached (in Redis when it is enabled), so a popular link
     * does not hit the database on every visit. Expiry is checked by the caller, because the cache entry
     * may outlive the moment the link expires.
     */
    @Cacheable(cacheNames = CACHE)
    @Transactional(readOnly = true)
    public Target resolve(String code) {
        Link link = links.findByCode(code).orElseThrow(() -> new NotFoundException("No link with code " + code));
        return new Target(link.getId(), link.getTargetUrl(), link.getExpiresAt());
    }

    @Transactional
    public void recordClick(Target target, String referer) {
        if (target.expiresAt() != null && !clock.instant().isBefore(target.expiresAt())) {
            throw new GoneException("This link has expired");
        }
        clicks.save(new ClickEvent(links.getReferenceById(target.linkId()), clock.instant(),
                UrlValidator.referrerHost(referer)));
    }

    @Transactional(readOnly = true)
    public LinkStats stats(String code) {
        Link link = links.findByCode(code).orElseThrow(() -> new NotFoundException("No link with code " + code));
        LocalDate since = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC).minusDays(6);
        return new LinkStats(link.getCode(), link.getTargetUrl(), link.getCreatedAt(), link.getExpiresAt(),
                clicks.countByLinkId(link.getId()),
                clicks.clicksPerDay(link.getId(), since),
                clicks.topReferrers(link.getId(), PageRequest.of(0, 5)));
    }

    private String uniqueRandomCode() {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String candidate = codes.next();
            if (!links.existsByCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique code");
    }

    private LinkResponse toResponse(Link link) {
        String base = properties.baseUrl().endsWith("/") ? properties.baseUrl() : properties.baseUrl() + "/";
        return new LinkResponse(link.getCode(), base + link.getCode(), link.getTargetUrl(),
                link.getCreatedAt(), link.getExpiresAt());
    }
}
