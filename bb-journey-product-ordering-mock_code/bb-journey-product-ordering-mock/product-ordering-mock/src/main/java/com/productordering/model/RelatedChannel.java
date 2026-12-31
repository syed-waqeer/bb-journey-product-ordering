package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RelatedChannel extends Extensible {
    private String role;
    private EntityRef channel;
}
