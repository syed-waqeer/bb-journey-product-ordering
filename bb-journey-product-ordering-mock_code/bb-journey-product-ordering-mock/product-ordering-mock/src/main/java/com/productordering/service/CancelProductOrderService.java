package com.productordering.service;

import com.productordering.model.CancelProductOrder;

public interface CancelProductOrderService {

    Page<CancelProductOrder> list(Integer offset, Integer limit);

    CancelProductOrder get(String id);

    CancelProductOrder create(CancelProductOrder request);
}
