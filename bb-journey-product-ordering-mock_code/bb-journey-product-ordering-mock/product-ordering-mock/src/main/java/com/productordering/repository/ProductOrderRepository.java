package com.productordering.repository;

import com.productordering.model.ProductOrder;
import org.springframework.stereotype.Repository;

@Repository
public class ProductOrderRepository extends InMemoryRepository<ProductOrder> {
    public ProductOrderRepository() {
        super(ProductOrder::getId);
    }
}
