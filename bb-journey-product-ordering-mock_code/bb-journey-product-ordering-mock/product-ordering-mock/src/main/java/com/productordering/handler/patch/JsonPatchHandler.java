package com.productordering.handler.patch;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.util.List;

/** JSON Patch (RFC 6902), where every path is a JSON Pointer. */
@Component
@RequiredArgsConstructor
public class JsonPatchHandler implements PatchHandler {

    private final ObjectMapper objectMapper;

    @Override
    public List<MediaType> supportedTypes() {
        return List.of(MediaType.parseMediaType("application/json-patch+json"));
    }

    @Override
    public JsonNode apply(JsonNode target, byte[] patch) {
        return JsonPatchEngine.apply(objectMapper, target, patch,
                (document, path) -> List.of(JsonPatchEngine.parsePointer(path)));
    }
}
