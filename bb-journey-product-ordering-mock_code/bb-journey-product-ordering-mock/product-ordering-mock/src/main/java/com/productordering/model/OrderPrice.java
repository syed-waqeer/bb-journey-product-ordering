package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class OrderPrice extends Extensible {
    private String name;
    private String description;
    private String priceType;
    private String recurringChargePeriod;
    private String unitOfMeasure;
    private EntityRef billingAccount;
    private EntityRef productOfferingPrice;
    private Price price;
    private List<Extensible> priceAlteration;
}
