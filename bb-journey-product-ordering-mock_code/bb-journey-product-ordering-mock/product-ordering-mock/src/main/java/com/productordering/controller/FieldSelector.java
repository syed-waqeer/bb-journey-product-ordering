package com.productordering.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Implements the "fields" query parameter for first-level attributes. */
@Component
@RequiredArgsConstructor
public class FieldSelector {

    private static final List<String> ALWAYS = List.of("id", "href", "@type");

    private final ObjectMapper objectMapper;

    public JsonNode select(Object resource, String fields) {
        ObjectNode node = objectMapper.valueToTree(resource);
        if (fields != null && !fields.isBlank()) {
            Set<String> keep = new HashSet<>(ALWAYS);
            Arrays.stream(fields.split(",")).map(String::trim).forEach(keep::add);
            node.retain(keep);
        }
        return node;
    }
}
