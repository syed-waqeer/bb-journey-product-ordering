package com.productordering.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

/** Used for all the *Ref schemas (AgreementRef, BillingAccountRef, ProductOfferingRef, ...). */
@Getter
@Setter
public class EntityRef extends Extensible {
    private String id;
    private String href;
    private String name;

    @JsonProperty("@referredType")
    private String referredType;
}
