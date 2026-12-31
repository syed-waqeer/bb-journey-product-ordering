package com.productordering.config;

import com.productordering.model.ProductOrder;
import com.productordering.repository.ProductOrderRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

/** Loads the sample orders so the mock returns data straight after start-up. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "mock.seed-data", havingValue = "true", matchIfMissing = true)
public class MockDataLoader implements CommandLineRunner {

    private final ProductOrderRepository repository;
    private final ObjectMapper objectMapper;

    @Override
    public void run(String... args) throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/mock/product-orders.json")) {
            for (ProductOrder order : objectMapper.readValue(in, ProductOrder[].class)) {
                repository.save(order);
            }
        }
    }
}
