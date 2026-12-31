package com.productordering.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/** The spec's Error schema. */
public record ApiError(
        @JsonProperty("@type") String type,
        String code,
        String reason,
        String message,
        String status) {
}
