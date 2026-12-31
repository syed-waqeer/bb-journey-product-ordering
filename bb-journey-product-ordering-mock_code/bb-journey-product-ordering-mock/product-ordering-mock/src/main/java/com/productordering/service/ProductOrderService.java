package com.productordering.service;

import com.productordering.model.ProductOrder;
import org.springframework.http.MediaType;

public interface ProductOrderService {

    Page<ProductOrder> list(ProductOrderFilter filter, Integer offset, Integer limit);

    ProductOrder get(String id);

    ProductOrder create(ProductOrder request);

    /** Applies a patch document; its format is decided by the content type. */
    ProductOrder patch(String id, MediaType contentType, byte[] patch);

    void delete(String id);
}
