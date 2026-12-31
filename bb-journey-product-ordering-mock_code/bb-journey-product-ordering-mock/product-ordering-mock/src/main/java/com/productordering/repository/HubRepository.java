package com.productordering.repository;

import com.productordering.model.Hub;
import org.springframework.stereotype.Repository;

@Repository
public class HubRepository extends InMemoryRepository<Hub> {
    public HubRepository() {
        super(Hub::getId);
    }
}
