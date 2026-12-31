package com.productordering.controller;

import com.productordering.model.Hub;
import com.productordering.service.HubService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/hub")
@RequiredArgsConstructor
public class HubController {

    private final HubService service;

    @PostMapping(consumes = "application/json", produces = "application/json")
    public ResponseEntity<Hub> subscribe(@RequestBody Hub request) {
        Hub hub = service.subscribe(request);
        return ResponseEntity.created(URI.create(hub.getHref())).body(hub);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> unsubscribe(@PathVariable("id") String id) {
        service.unsubscribe(id);
        return ResponseEntity.noContent().build();
    }
}
