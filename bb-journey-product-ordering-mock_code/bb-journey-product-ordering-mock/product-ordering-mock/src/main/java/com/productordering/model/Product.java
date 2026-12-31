package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class Product extends EntityRef {
    private Boolean isBundle;
    private EntityRef productSpecification;
    private List<Extensible> productCharacteristic;
}
