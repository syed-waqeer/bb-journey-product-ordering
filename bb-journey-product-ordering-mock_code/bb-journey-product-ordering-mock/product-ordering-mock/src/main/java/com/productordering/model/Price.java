package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class Price extends Extensible {
    private BigDecimal percentage;
    private BigDecimal taxRate;
    private Money dutyFreeAmount;
    private Money taxIncludedAmount;
}
