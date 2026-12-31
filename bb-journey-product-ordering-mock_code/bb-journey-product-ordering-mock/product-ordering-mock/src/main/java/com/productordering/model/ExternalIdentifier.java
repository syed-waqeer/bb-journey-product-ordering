package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ExternalIdentifier extends Extensible {
    private String id;
    private String owner;
    private String externalIdentifierType;
}
