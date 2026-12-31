package com.productordering.controller;

import com.productordering.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/** Client side of the event flow: the /listener endpoints log what they receive. */
@RestController
public class EventListenerController {

    private static final Logger log = LoggerFactory.getLogger(EventListenerController.class);

    private static final Set<String> EVENTS = Set.of(
            "cancelProductOrderCreateEvent",
            "cancelProductOrderInformationRequiredEvent",
            "cancelProductOrderStateChangeEvent",
            "productOrderAttributeValueChangeEvent",
            "productOrderCreateEvent",
            "productOrderDeleteEvent",
            "productOrderErrorMessageEvent",
            "productOrderInformationRequiredEvent",
            "productOrderJeopardyAlertEvent",
            "productOrderMilestoneEvent",
            "productOrderStateChangeEvent");

    @PostMapping(value = "/listener/{eventName}", consumes = "application/json")
    public ResponseEntity<Void> receive(@PathVariable("eventName") String eventName, @RequestBody JsonNode event) {
        if (!EVENTS.contains(eventName)) {
            throw ApiException.notFound("Listener", eventName);
        }
        log.info("Received {} with eventId {}", eventName, event.path("eventId").asText());
        return ResponseEntity.noContent().build();
    }
}
