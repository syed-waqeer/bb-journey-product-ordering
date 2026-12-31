package com.productordering.controller;

import com.productordering.model.CancelProductOrder;
import com.productordering.service.CancelProductOrderService;
import com.productordering.service.Page;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/cancelProductOrder")
@RequiredArgsConstructor
public class CancelProductOrderController {

    private final CancelProductOrderService service;
    private final FieldSelector fieldSelector;

    @GetMapping(produces = "application/json")
    public ResponseEntity<List<JsonNode>> list(
            @RequestParam(name = "fields", required = false) String fields,
            @RequestParam(name = "offset", required = false) Integer offset,
            @RequestParam(name = "limit", required = false) Integer limit) {
        Page<CancelProductOrder> page = service.list(offset, limit);
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(page.total()))
                .header("X-Result-Count", String.valueOf(page.items().size()))
                .body(page.items().stream().map(task -> fieldSelector.select(task, fields)).toList());
    }

    @GetMapping(value = "/{id}", produces = "application/json")
    public JsonNode get(@PathVariable("id") String id,
                        @RequestParam(name = "fields", required = false) String fields) {
        return fieldSelector.select(service.get(id), fields);
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    public ResponseEntity<JsonNode> create(@RequestBody CancelProductOrder request,
                                           @RequestParam(name = "fields", required = false) String fields) {
        CancelProductOrder created = service.create(request);
        return ResponseEntity.created(URI.create(created.getHref())).body(fieldSelector.select(created, fields));
    }
}
