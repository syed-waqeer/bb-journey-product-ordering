package com.productordering.handler.patch;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.MediaType;

import java.util.List;

/** Strategy for one patch format. To support a new content type, add another implementation. */
public interface PatchHandler {

    List<MediaType> supportedTypes();

    /**
     * @param target the current resource; the handler may modify it
     * @param patch  the raw request body
     * @return the patched resource
     */
    JsonNode apply(JsonNode target, byte[] patch);
}
