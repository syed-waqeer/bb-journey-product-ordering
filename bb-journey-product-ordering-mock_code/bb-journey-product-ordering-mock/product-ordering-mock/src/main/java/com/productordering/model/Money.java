package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class Money {
    private String unit;
    private BigDecimal value;
}
