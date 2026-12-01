package io.github.de1niz.shortener.link;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UrlValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {"https://github.com/De1niz", "http://example.com/a?b=c#d", "  https://example.com  "})
    void acceptsHttpAndHttps(String url) {
        assertThat(UrlValidator.normalize(url)).isEqualTo(url.trim());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ftp://example.com", "javascript:alert(1)", "example.com", "https://", "not a url"})
    void rejectsEverythingElse(String url) {
        assertThatThrownBy(() -> UrlValidator.normalize(url)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "https://www.google.com/search?q=x, google.com",
            "https://t.co/abc, t.co",
            "'', direct",
            "garbage, direct"
    })
    void readsTheReferrerHost(String referer, String expected) {
        assertThat(UrlValidator.referrerHost(referer)).isEqualTo(expected);
    }
}
