package io.github.de1niz.shortener.link;

import java.time.LocalDate;

/** Number of clicks on one day. Built directly by a JPQL constructor expression. */
public record DailyClicks(LocalDate date, Long clicks) {
}
