package com.productordering.service.impl;

import com.productordering.event.EventPublisher;
import com.productordering.exception.ApiException;
import com.productordering.handler.patch.PatchHandlerRegistry;
import com.productordering.model.ProductOrder;
import com.productordering.model.ProductOrderItem;
import com.productordering.model.ProductOrderState;
import com.productordering.repository.ProductOrderRepository;
import com.productordering.service.Page;
import com.productordering.service.ProductOrderFilter;
import com.productordering.service.ProductOrderService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ProductOrderServiceImpl implements ProductOrderService {

    /** Attributes that exist on ProductOrder but not on ProductOrder_MVO. */
    private static final List<String> READ_ONLY = List.of("id", "href", "creationDate", "requestedInitialState");

    private final ProductOrderRepository repository;
    private final PatchHandlerRegistry patchHandlers;
    private final EventPublisher events;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public ProductOrderServiceImpl(ProductOrderRepository repository,
                                   PatchHandlerRegistry patchHandlers,
                                   EventPublisher events,
                                   ObjectMapper objectMapper,
                                   @Value("${product-ordering.base-url}") String baseUrl) {
        this.repository = repository;
        this.patchHandlers = patchHandlers;
        this.events = events;
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
    }

    @Override
    public Page<ProductOrder> list(ProductOrderFilter filter, Integer offset, Integer limit) {
        return Page.of(repository.findAll().stream().filter(filter::matches).toList(), offset, limit);
    }

    @Override
    public ProductOrder get(String id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("ProductOrder", id));
    }

    @Override
    public ProductOrder create(ProductOrder order) {
        validate(order);
        ProductOrderState initial = order.getRequestedInitialState();
        if (initial != null && initial != ProductOrderState.ACKNOWLEDGED && initial != ProductOrderState.DRAFT) {
            throw ApiException.badRequest("requestedInitialState must be acknowledged or draft");
        }
        if (isBlank(order.getId())) {
            order.setId(UUID.randomUUID().toString());
        }
        order.setHref(baseUrl + "/productOrder/" + order.getId());
        order.setCreationDate(OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS));
        order.setState(initial == null ? ProductOrderState.ACKNOWLEDGED : initial);
        // Set by the server later in the life cycle, so ignored on create
        order.setCompletionDate(null);
        order.setExpectedCompletionDate(null);
        order.setCancellationDate(null);
        order.setCancellationReason(null);

        repository.insert(order);
        publish("ProductOrderCreateEvent", order);
        return order;
    }

    @Override
    public ProductOrder patch(String id, MediaType contentType, byte[] patch) {
        AtomicReference<ProductOrder> before = new AtomicReference<>();
        ProductOrder updated = repository.update(id, current -> {
            before.set(current);
            return applyPatch(current, contentType, patch);
        }).orElseThrow(() -> ApiException.notFound("ProductOrder", id));

        publish(before.get().getState() == updated.getState()
                ? "ProductOrderAttributeValueChangeEvent"
                : "ProductOrderStateChangeEvent", updated);
        return updated;
    }

    @Override
    public void delete(String id) {
        ProductOrder order = get(id);
        if (!repository.deleteById(id)) {
            throw ApiException.notFound("ProductOrder", id);
        }
        publish("ProductOrderDeleteEvent", order);
    }

    private ProductOrder applyPatch(ProductOrder current, MediaType contentType, byte[] patch) {
        JsonNode original = objectMapper.valueToTree(current);
        JsonNode patched = patchHandlers.forContentType(contentType).apply(original.deepCopy(), patch);
        for (String field : READ_ONLY) {
            if (!Objects.equals(original.get(field), patched.get(field))) {
                throw ApiException.badRequest(field + " cannot be changed");
            }
        }
        try {
            ProductOrder result = objectMapper.treeToValue(patched, ProductOrder.class);
            validate(result);
            return result;
        } catch (JsonProcessingException e) {
            throw ApiException.badRequest("The patch gives an invalid ProductOrder: " + e.getOriginalMessage());
        }
    }

    private static void validate(ProductOrder order) {
        if (isBlank(order.getType())) {
            throw ApiException.badRequest("@type is required");
        }
        if (order.getProductOrderItem() == null || order.getProductOrderItem().isEmpty()) {
            throw ApiException.badRequest("productOrderItem must have at least one entry");
        }
        for (ProductOrderItem item : order.getProductOrderItem()) {
            if (item == null || isBlank(item.getId()) || item.getAction() == null || isBlank(item.getType())) {
                throw ApiException.badRequest("Every productOrderItem needs id, action and @type");
            }
        }
    }

    private void publish(String eventType, ProductOrder order) {
        events.publish(eventType, "productOrder", objectMapper.valueToTree(order));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
