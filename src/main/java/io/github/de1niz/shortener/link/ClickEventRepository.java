package io.github.de1niz.shortener.link;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ClickEventRepository extends JpaRepository<ClickEvent, Long> {

    long countByLinkId(Long linkId);

    @Query("""
            select new io.github.de1niz.shortener.link.DailyClicks(c.clickedOn, count(c))
            from ClickEvent c
            where c.link.id = :linkId and c.clickedOn >= :since
            group by c.clickedOn
            order by c.clickedOn
            """)
    List<DailyClicks> clicksPerDay(@Param("linkId") Long linkId, @Param("since") LocalDate since);

    @Query("""
            select new io.github.de1niz.shortener.link.ReferrerClicks(c.referrer, count(c))
            from ClickEvent c
            where c.link.id = :linkId
            group by c.referrer
            order by count(c) desc
            """)
    List<ReferrerClicks> topReferrers(@Param("linkId") Long linkId, Pageable pageable);
}
