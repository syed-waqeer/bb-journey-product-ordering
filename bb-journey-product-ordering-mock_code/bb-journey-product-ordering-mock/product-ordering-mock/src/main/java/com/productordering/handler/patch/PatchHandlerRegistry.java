package com.productordering.handler.patch;

import com.productordering.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.util.List;

/** Finds the PatchHandler for a request's Content-Type. */
@Component
public class PatchHandlerRegistry {

    private final List<PatchHandler> handlers;

    public PatchHandlerRegistry(List<PatchHandler> handlers) {
        this.handlers = handlers;
    }

    public PatchHandler forContentType(MediaType contentType) {
        return handlers.stream()
                .filter(h -> h.supportedTypes().stream().anyMatch(type -> type.includes(contentType)))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Content type " + contentType + " is not supported"));
    }
}
