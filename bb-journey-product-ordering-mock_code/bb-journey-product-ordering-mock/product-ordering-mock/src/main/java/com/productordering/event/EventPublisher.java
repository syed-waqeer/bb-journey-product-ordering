package com.productordering.event;

import com.productordering.model.Hub;
import com.productordering.repository.HubRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Sends events to every hub subscriber in the background. Failed deliveries are logged, not retried. */
@Component
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final HubRepository hubs;
    private final RestTemplate restTemplate;

    public EventPublisher(HubRepository hubs, RestTemplate restTemplate) {
        this.hubs = hubs;
        this.restTemplate = restTemplate;
    }

    @Async
    public void publish(String eventType, String resourceName, JsonNode resource) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("@type", eventType);
        event.put("eventId", UUID.randomUUID().toString());
        event.put("eventTime", OffsetDateTime.now(ZoneOffset.UTC).toString());
        event.put("eventType", eventType);
        event.put("event", Map.of(resourceName, resource));
        log.info("Event {} for {} {}", eventType, resourceName, resource.path("id").asText());

        for (Hub hub : hubs.findAll()) {
            if (wants(hub, eventType)) {
                try {
                    restTemplate.postForEntity(hub.getCallback(), event, Void.class);
                } catch (RestClientException | IllegalArgumentException e) {
                    log.warn("Could not deliver {} to {}: {}", eventType, hub.getCallback(), e.getMessage());
                }
            }
        }
    }

    /** Supports a simple hub query such as "eventType=ProductOrderCreateEvent". */
    private static boolean wants(Hub hub, String eventType) {
        String query = hub.getQuery();
        return query == null || !query.startsWith("eventType=")
                || query.substring("eventType=".length()).equals(eventType);
    }
}
