package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderItemRelationship extends Extensible {
    private String id;
    private String relationshipType;
}
