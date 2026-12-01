package com.hyeon.lim.consumer.service;

import com.hyeon.lim.consumer.domain.AdClickEvent;
import com.hyeon.lim.consumer.domain.SearchLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.function.Predicate;

// Returns null for unparseable payloads or ones missing required fields.
@Component
public class EventParser {

    private static final Logger log = LoggerFactory.getLogger(EventParser.class);

    private final JsonMapper jsonMapper;

    public EventParser(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public SearchLog parseSearch(String payload) {
        return parse(payload, SearchLog.class,
                s -> s.eventId() != null && s.userId() != null && s.text() != null && s.at() != null);
    }

    public AdClickEvent parseAdClick(String payload) {
        return parse(payload, AdClickEvent.class,
                c -> c.eventId() != null && c.eventType() != null && c.recommendId() != null
                        && c.productId() != null && c.at() != null);
    }

    // ponytail: malformed payloads are acked and dropped after logging; add a dead-letter topic if they need replaying
    private <T> T parse(String payload, Class<T> type, Predicate<T> hasRequiredFields) {
        T event;

        try {
            event = jsonMapper.readValue(payload, type);
        } catch (JacksonException e) {
            log.error("{} parse failed: {}", type.getSimpleName(), payload, e);
            return null;
        }

        if (event == null || !hasRequiredFields.test(event)) {
            log.error("{} missing required fields: {}", type.getSimpleName(), payload);
            return null;
        }

        return event;
    }
}
