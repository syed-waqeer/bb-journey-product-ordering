package com.productordering.service;

import com.productordering.model.EntityRef;
import com.productordering.model.ProductOrder;
import com.productordering.model.ProductOrderState;

import java.time.OffsetDateTime;
import java.util.List;

/** Query filters of GET /productOrder. A null value means "no filter". */
public record ProductOrderFilter(
        OffsetDateTime creationDate,
        String billingAccountId,
        String csaId,
        String cugId,
        String solutionIdentificationNumber,
        List<ProductOrderState> states) {

    public boolean matches(ProductOrder order) {
        return (creationDate == null || order.getCreationDate() != null
                        && creationDate.isEqual(order.getCreationDate()))
                && (states == null || states.isEmpty() || states.contains(order.getState()))
                && (billingAccountId == null || hasBillingAccount(order))
                && hasExternalId(order, "CSAId", csaId)
                && hasExternalId(order, "CUGId", cugId)
                && hasExternalId(order, "solutionIdentificationNumber", solutionIdentificationNumber);
    }

    private boolean hasBillingAccount(ProductOrder order) {
        return isAccount(order.getBillingAccount())
                || order.getProductOrderItem() != null && order.getProductOrderItem().stream()
                        .anyMatch(item -> isAccount(item.getBillingAccount()));
    }

    private boolean isAccount(EntityRef ref) {
        return ref != null && billingAccountId.equals(ref.getId());
    }

    /**
     * Assumption: the spec does not say where these ids live on an order, so the
     * service looks for an externalId entry with that externalIdentifierType.
     */
    private static boolean hasExternalId(ProductOrder order, String idType, String expected) {
        return expected == null || order.getExternalId() != null && order.getExternalId().stream()
                .anyMatch(e -> idType.equals(e.getExternalIdentifierType()) && expected.equals(e.getId()));
    }
}
