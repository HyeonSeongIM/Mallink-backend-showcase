package com.hyeon.lim.consumer.service;

import com.hyeon.lim.consumer.domain.AdClickEvent;
import com.hyeon.lim.consumer.domain.SearchLog;
import com.hyeon.lim.consumer.store.SearchStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

// ponytail: ad clicks are only validated and logged; add storage once the consumer has a use for them
@Service
public class EventLogService {

    private static final Logger log = LoggerFactory.getLogger(EventLogService.class);
    private static final Duration FUTURE_TOLERANCE = Duration.ofMinutes(1);

    private final EventParser parser;
    private final SearchStore searchStore;

    public EventLogService(EventParser parser, SearchStore searchStore) {
        this.parser = parser;
        this.searchStore = searchStore;
    }

    public void processSearch(String payload, Instant publishedAt) {
        SearchLog search = parser.parseSearch(payload);

        if (search == null) {
            return;
        }

        if (isAhead(search.at(), publishedAt)) {
            log.warn("Search at {} is ahead of publishTime {}, correcting: eventId={}", search.at(), publishedAt, search.eventId());
            search = search.withAt(publishedAt);
        }

        Instant cutoff = Instant.now().minus(SearchStore.WINDOW);

        if (search.at().isBefore(cutoff)) {
            log.info("Search too late, dropping: eventId={}, at={}", search.eventId(), search.at());
            return;
        }

        List<String> queue = searchStore.add(search, cutoff);
        log.info("Search stored: eventId={}, userId={}, tags={}, queue={}",
                search.eventId(), search.userId(), SearchStore.tagsOf(search), queue);
    }

    public void processAdClick(String payload) {
        AdClickEvent click = parser.parseAdClick(payload);

        if (click != null) {
            log.info("Ad click received: {}", click);
        }
    }

    // at is client-supplied; anything beyond publishTime + tolerance is clock skew
    static boolean isAhead(Instant at, Instant publishedAt) {
        return at.isAfter(publishedAt.plus(FUTURE_TOLERANCE));
    }
}
