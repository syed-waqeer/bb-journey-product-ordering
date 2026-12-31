package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ProductOrderItem extends Extensible {
    private String id;
    private Integer quantity;
    private ItemAction action;
    private ProductOrderState state;
    private EntityRef appointment;
    private EntityRef billingAccount;
    private EntityRef productOffering;
    private Product product;
    private List<OrderPrice> itemPrice;
    private List<OrderPrice> itemTotalPrice;
    private List<Extensible> itemTerm;
    private List<Note> note;
    private List<EntityRef> payment;
    private List<EntityRef> qualification;
    private List<ProductOrderItem> productOrderItem;
    private List<OrderItemRelationship> productOrderItemRelationship;
}
