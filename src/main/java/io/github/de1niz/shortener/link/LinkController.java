package io.github.de1niz.shortener.link;

import io.github.de1niz.shortener.link.LinkDtos.CreateLinkRequest;
import io.github.de1niz.shortener.link.LinkDtos.LinkResponse;
import io.github.de1niz.shortener.link.LinkDtos.LinkStats;
import io.github.de1niz.shortener.link.LinkDtos.Target;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@Tag(name = "Links")
public class LinkController {

    private final LinkService service;

    public LinkController(LinkService service) {
        this.service = service;
    }

    @PostMapping("/api/links")
    @Operation(summary = "Shorten a URL")
    public ResponseEntity<LinkResponse> create(@Valid @RequestBody CreateLinkRequest request) {
        LinkResponse link = service.create(request);
        return ResponseEntity.created(URI.create(link.shortUrl())).body(link);
    }

    @GetMapping("/api/links/{code}/stats")
    @Operation(summary = "Clicks in total, per day for the last 7 days, and by referring site")
    public LinkStats stats(@PathVariable String code) {
        return service.stats(code);
    }

    /**
     * The redirect itself. The pattern excludes dots, so paths such as {@code /swagger-ui.html}
     * or {@code /favicon.ico} are never taken for a code.
     */
    @GetMapping("/{code:[A-Za-z0-9_-]{3,30}}")
    @Operation(summary = "Follow a short link (302 redirect)")
    public ResponseEntity<Void> redirect(@PathVariable String code,
                                         @RequestHeader(value = HttpHeaders.REFERER, required = false) String referer) {
        Target target = service.resolve(code);
        service.recordClick(target, referer);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(target.url())).build();
    }
}
