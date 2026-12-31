package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class CancelProductOrder extends Extensible {
    private String id;
    private String href;
    private EntityRef productOrder;
    private String cancellationReason;
    private OffsetDateTime creationDate;
    private OffsetDateTime requestedCancellationDate;
    private OffsetDateTime effectiveCancellationDate;
    private TaskState state;
}
