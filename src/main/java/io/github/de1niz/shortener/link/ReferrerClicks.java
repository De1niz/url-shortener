package io.github.de1niz.shortener.link;

/** Number of clicks that came from one referring site. Built directly by a JPQL constructor expression. */
public record ReferrerClicks(String referrer, Long clicks) {
}
