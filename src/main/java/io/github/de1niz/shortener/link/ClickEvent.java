package io.github.de1niz.shortener.link;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** One visit to a short link. The day is stored separately so clicks can be grouped by day in any database. */
@Entity
@Table(name = "click_events", indexes = @Index(name = "idx_clicks_link_day", columnList = "link_id, clicked_on"))
public class ClickEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "link_id", nullable = false)
    private Link link;

    @Column(name = "clicked_at", nullable = false)
    private Instant clickedAt;

    @Column(name = "clicked_on", nullable = false)
    private LocalDate clickedOn;

    /** The referring site's host name, or {@code direct} when there was none. */
    @Column(nullable = false, length = 255)
    private String referrer;

    protected ClickEvent() {
        // for JPA
    }

    public ClickEvent(Link link, Instant clickedAt, String referrer) {
        this.link = link;
        this.clickedAt = clickedAt;
        this.clickedOn = LocalDate.ofInstant(clickedAt, ZoneOffset.UTC);
        this.referrer = referrer;
    }

    public Instant getClickedAt() {
        return clickedAt;
    }

    public LocalDate getClickedOn() {
        return clickedOn;
    }

    public String getReferrer() {
        return referrer;
    }
}
