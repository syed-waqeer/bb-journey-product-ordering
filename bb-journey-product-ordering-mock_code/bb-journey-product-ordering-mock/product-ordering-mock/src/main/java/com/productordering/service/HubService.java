package com.productordering.service;

import com.productordering.model.Hub;

public interface HubService {

    Hub subscribe(Hub request);

    void unsubscribe(String id);
}
