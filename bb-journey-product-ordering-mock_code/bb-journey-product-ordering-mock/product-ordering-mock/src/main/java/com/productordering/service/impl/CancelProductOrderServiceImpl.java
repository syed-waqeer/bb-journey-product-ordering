package com.productordering.service.impl;

import com.productordering.event.EventPublisher;
import com.productordering.exception.ApiException;
import com.productordering.model.CancelProductOrder;
import com.productordering.model.ProductOrder;
import com.productordering.model.ProductOrderState;
import com.productordering.model.TaskState;
import com.productordering.repository.CancelProductOrderRepository;
import com.productordering.repository.ProductOrderRepository;
import com.productordering.service.CancelProductOrderService;
import com.productordering.service.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** The service cancels the order at once, so the returned task is already done. */
@Service
public class CancelProductOrderServiceImpl implements CancelProductOrderService {

    private final CancelProductOrderRepository repository;
    private final ProductOrderRepository orders;
    private final EventPublisher events;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public CancelProductOrderServiceImpl(CancelProductOrderRepository repository,
                                         ProductOrderRepository orders,
                                         EventPublisher events,
                                         ObjectMapper objectMapper,
                                         @Value("${product-ordering.base-url}") String baseUrl) {
        this.repository = repository;
        this.orders = orders;
        this.events = events;
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
    }

    @Override
    public Page<CancelProductOrder> list(Integer offset, Integer limit) {
        return Page.of(repository.findAll(), offset, limit);
    }

    @Override
    public CancelProductOrder get(String id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("CancelProductOrder", id));
    }

    @Override
    public CancelProductOrder create(CancelProductOrder task) {
        if (task.getType() == null || task.getProductOrder() == null || task.getProductOrder().getId() == null) {
            throw ApiException.badRequest("@type and productOrder.id are required");
        }
        String id = task.getId() == null ? UUID.randomUUID().toString() : task.getId();
        if (repository.findById(id).isPresent()) {
            throw ApiException.conflict("CancelProductOrder " + id + " already exists");
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS);
        String orderId = task.getProductOrder().getId();
        ProductOrder cancelled = orders.update(orderId, order -> cancel(order, task.getCancellationReason(), now))
                .orElseThrow(() -> ApiException.notFound("ProductOrder", orderId));

        task.setId(id);
        task.setHref(baseUrl + "/cancelProductOrder/" + id);
        task.setCreationDate(now);
        task.setEffectiveCancellationDate(now);
        task.setState(TaskState.done);
        repository.insert(task);

        events.publish("CancelProductOrderCreateEvent", "cancelProductOrder", objectMapper.valueToTree(task));
        events.publish("ProductOrderStateChangeEvent", "productOrder", objectMapper.valueToTree(cancelled));
        return task;
    }

    private ProductOrder cancel(ProductOrder current, String reason, OffsetDateTime now) {
        if (current.getState() != null && current.getState().isTerminal()) {
            throw ApiException.conflict("ProductOrder " + current.getId() + " is already "
                    + current.getState().getValue() + " and cannot be cancelled");
        }
        // Work on a copy: other requests may be reading the stored object
        ProductOrder order = objectMapper.convertValue(current, ProductOrder.class);
        order.setState(ProductOrderState.CANCELLED);
        order.setCancellationDate(now);
        order.setCancellationReason(reason);
        return order;
    }
}
