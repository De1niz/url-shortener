package io.github.de1niz.shortener.link;

import io.github.de1niz.shortener.common.ConflictException;
import io.github.de1niz.shortener.common.GoneException;
import io.github.de1niz.shortener.config.AppProperties;
import io.github.de1niz.shortener.link.LinkDtos.CreateLinkRequest;
import io.github.de1niz.shortener.link.LinkDtos.LinkResponse;
import io.github.de1niz.shortener.link.LinkDtos.Target;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LinkServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-25T12:00:00Z");

    @Mock
    private LinkRepository links;

    @Mock
    private ClickEventRepository clicks;

    @Mock
    private CodeGenerator codes;

    private LinkService service;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties("https://sho.rt", new AppProperties.RateLimit(20, 10));
        service = new LinkService(links, clicks, codes, properties, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createsALinkWithARandomCodeAndExpiry() {
        when(codes.next()).thenReturn("aB3dE6g");
        when(links.existsByCode("aB3dE6g")).thenReturn(false);
        when(links.save(any(Link.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LinkResponse link = service.create(new CreateLinkRequest("https://github.com/De1niz", null, 7));

        assertThat(link.code()).isEqualTo("aB3dE6g");
        assertThat(link.shortUrl()).isEqualTo("https://sho.rt/aB3dE6g");
        assertThat(link.expiresAt()).isEqualTo(Instant.parse("2026-12-02T12:00:00Z"));
    }

    @Test
    void triesAgainWhenARandomCodeIsTaken() {
        when(codes.next()).thenReturn("taken01", "free002");
        when(links.existsByCode("taken01")).thenReturn(true);
        when(links.existsByCode("free002")).thenReturn(false);
        when(links.save(any(Link.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.create(new CreateLinkRequest("https://example.com", null, null)).code())
                .isEqualTo("free002");
    }

    @Test
    void refusesATakenAlias() {
        when(links.existsByCode("my-github")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CreateLinkRequest("https://example.com", "my-github", null)))
                .isInstanceOf(ConflictException.class);
        verify(links, never()).save(any());
    }

    @Test
    void refusesAReservedAlias() {
        assertThatThrownBy(() -> service.create(new CreateLinkRequest("https://example.com", "API", null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("reserved");
    }

    @Test
    void anExpiredLinkIsGoneAndItsClickIsNotRecorded() {
        Target expired = new Target(1L, "https://example.com", NOW.minusSeconds(1));

        assertThatThrownBy(() -> service.recordClick(expired, null)).isInstanceOf(GoneException.class);
        verify(clicks, never()).save(any());
    }
}
