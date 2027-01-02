package com.productordering.service.impl;

import com.productordering.exception.ApiException;
import com.productordering.model.Hub;
import com.productordering.repository.HubRepository;
import com.productordering.service.HubService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class HubServiceImpl implements HubService {

    private final HubRepository repository;
    private final String baseUrl;

    public HubServiceImpl(HubRepository repository, @Value("${product-ordering.base-url}") String baseUrl) {
        this.repository = repository;
        this.baseUrl = baseUrl;
    }

    @Override
    public Hub subscribe(Hub hub) {
        // A real service should also restrict which hosts may be called back
        if (hub.getCallback() == null || !hub.getCallback().matches("https?://\\S+")) {
            throw ApiException.badRequest("callback must be an http or https URL");
        }
        hub.setId(UUID.randomUUID().toString());
        hub.setHref(baseUrl + "/hub/" + hub.getId());
        return repository.insert(hub);
    }

    @Override
    public void unsubscribe(String id) {
        if (!repository.deleteById(id)) {
            throw ApiException.notFound("Hub", id);
        }
    }
}
