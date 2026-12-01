package com.hyeon.lim.consumer.listener;

import com.google.cloud.spring.pubsub.core.PubSubTemplate;
import com.hyeon.lim.consumer.service.EventLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.function.BiConsumer;

// 백엔드가 이벤트 종류마다 토픽을 나눠 발행하므로 구독도 종류마다 하나씩
@Component
public class EventSubscriber {

    private static final Logger log = LoggerFactory.getLogger(EventSubscriber.class);

    private final PubSubTemplate pubSubTemplate;
    private final EventMessageHandler handler;
    private final EventLogService eventLogService;
    private final String searchSubscription;
    private final String adClickSubscription;

    public EventSubscriber(PubSubTemplate pubSubTemplate, EventMessageHandler handler,
                           EventLogService eventLogService,
                           @Value("${mallink.search.subscription}") String searchSubscription,
                           @Value("${mallink.ad-click.subscription}") String adClickSubscription) {
        this.pubSubTemplate = pubSubTemplate;
        this.handler = handler;
        this.eventLogService = eventLogService;
        this.searchSubscription = searchSubscription;
        this.adClickSubscription = adClickSubscription;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void subscribe() {
        subscribe(searchSubscription, eventLogService::processSearch);
        subscribe(adClickSubscription, (payload, publishedAt) -> eventLogService.processAdClick(payload));
    }

    private void subscribe(String subscription, BiConsumer<String, Instant> processor) {
        pubSubTemplate.subscribe(subscription, message -> handler.handle(subscription, message, processor));
        log.info("Subscribed to {}", subscription);
    }
}
