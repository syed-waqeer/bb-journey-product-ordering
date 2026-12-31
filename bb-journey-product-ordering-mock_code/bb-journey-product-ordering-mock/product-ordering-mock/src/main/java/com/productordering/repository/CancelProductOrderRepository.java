package com.productordering.repository;

import com.productordering.model.CancelProductOrder;
import org.springframework.stereotype.Repository;

@Repository
public class CancelProductOrderRepository extends InMemoryRepository<CancelProductOrder> {
    public CancelProductOrderRepository() {
        super(CancelProductOrder::getId);
    }
}
