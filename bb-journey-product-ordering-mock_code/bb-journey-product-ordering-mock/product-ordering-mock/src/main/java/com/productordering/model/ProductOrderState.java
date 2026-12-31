package com.productordering.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.EnumSet;

public enum ProductOrderState {
    DRAFT("draft"),
    ACKNOWLEDGED("acknowledged"),
    REJECTED("rejected"),
    PENDING("pending"),
    HELD("held"),
    IN_PROGRESS("inProgress"),
    IN_PROGRESS_ACCEPTED("inProgress.accepted"),
    CANCELLED("cancelled"),
    COMPLETED("completed"),
    FAILED("failed"),
    PARTIAL("partial"),
    ASSESSING_CANCELLATION("assessingCancellation"),
    PENDING_CANCELLATION("pendingCancellation"),
    ASSESSING_AMENDMENT("assessingAmendment");

    private static final EnumSet<ProductOrderState> TERMINAL =
            EnumSet.of(REJECTED, CANCELLED, COMPLETED, FAILED, PARTIAL);

    private final String value;

    ProductOrderState(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    public boolean isTerminal() {
        return TERMINAL.contains(this);
    }

    @JsonCreator
    public static ProductOrderState fromValue(String value) {
        for (ProductOrderState state : values()) {
            if (state.value.equals(value)) {
                return state;
            }
        }
        throw new IllegalArgumentException("Unknown state: " + value);
    }
}
