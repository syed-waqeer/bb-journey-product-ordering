package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.List;

@Getter
@Setter
public class ProductOrder extends Extensible {
    private String id;
    private String href;
    private String category;
    private String description;
    private String priority;
    private String notificationContact;
    private ProductOrderState state;
    private ProductOrderState requestedInitialState;
    private OffsetDateTime creationDate;
    private OffsetDateTime requestedStartDate;
    private OffsetDateTime requestedCompletionDate;
    private OffsetDateTime expectedCompletionDate;
    private OffsetDateTime completionDate;
    private OffsetDateTime cancellationDate;
    private String cancellationReason;
    private EntityRef billingAccount;
    private List<EntityRef> agreement;
    private List<EntityRef> payment;
    private List<EntityRef> productOfferingQualification;
    private List<EntityRef> quote;
    private List<ExternalIdentifier> externalId;
    private List<RelatedChannel> channel;
    private List<Note> note;
    private List<OrderPrice> orderTotalPrice;
    private List<Extensible> orderRelationship;
    private List<Extensible> productOrderErrorMessage;
    private List<Extensible> productOrderJeopardyAlert;
    private List<Extensible> productOrderMilestone;
    private List<RelatedParty> relatedParty;
    private List<ProductOrderItem> productOrderItem;
}
