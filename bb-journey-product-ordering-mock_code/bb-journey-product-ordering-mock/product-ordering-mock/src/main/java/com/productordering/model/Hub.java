package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Hub extends Extensible {
    private String id;
    private String href;
    private String callback;
    private String query;
}
