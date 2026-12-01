package com.hyeon.lim.consumer.service;

import com.hyeon.lim.consumer.domain.SearchLog;
import com.hyeon.lim.consumer.store.SearchStore;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class EventLogServiceTest {

    private final SearchStore store = mock(SearchStore.class);
    private final EventLogService service = new EventLogService(new EventParser(JsonMapper.builder().build()), store);

    @Test
    void correctsFutureSearchAtToPublishTime() {
        Instant publishedAt = Instant.now();

        service.processSearch(payload(publishedAt.plusSeconds(3600)), publishedAt);

        assertEquals(publishedAt, storedAt());
    }

    @Test
    void keepsSearchAtWithinTolerance() {
        Instant publishedAt = Instant.now();
        Instant at = publishedAt.plusSeconds(60);

        service.processSearch(payload(at), publishedAt);

        assertEquals(at, storedAt());
    }

    private Instant storedAt() {
        ArgumentCaptor<SearchLog> captor = ArgumentCaptor.forClass(SearchLog.class);
        verify(store).add(captor.capture(), any());
        return captor.getValue().at();
    }

    private static String payload(Instant at) {
        return """
                {"eventId":"%s","userId":1,"text":"검은 니트","at":"%s","visualQuery":"black knit"}
                """.formatted(UUID.randomUUID(), at);
    }
}
