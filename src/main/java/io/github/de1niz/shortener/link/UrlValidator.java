package io.github.de1niz.shortener.link;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Accepts only absolute http and https URLs with a host. */
final class UrlValidator {

    private UrlValidator() {
    }

    static String normalize(String raw) {
        String url = raw.trim();
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Not a valid URL: " + raw);
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new IllegalArgumentException("Only http and https URLs can be shortened");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("The URL must have a host, like https://example.com");
        }
        return url;
    }

    /** The host of a Referer header, or {@code direct} when there is none or it cannot be read. */
    static String referrerHost(String referer) {
        if (referer == null || referer.isBlank()) {
            return "direct";
        }
        try {
            String host = new URI(referer.trim()).getHost();
            if (host == null) {
                return "direct";
            }
            host = host.toLowerCase(Locale.ROOT);
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (URISyntaxException e) {
            return "direct";
        }
    }
}
