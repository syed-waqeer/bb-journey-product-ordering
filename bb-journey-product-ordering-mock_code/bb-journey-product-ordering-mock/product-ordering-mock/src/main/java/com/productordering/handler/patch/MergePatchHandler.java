package com.productordering.handler.patch;

import com.productordering.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

/** JSON Merge Patch (RFC 7396). Plain application/json is treated the same way. */
@Component
@RequiredArgsConstructor
public class MergePatchHandler implements PatchHandler {

    private final ObjectMapper objectMapper;

    @Override
    public List<MediaType> supportedTypes() {
        return List.of(MediaType.APPLICATION_JSON, MediaType.parseMediaType("application/merge-patch+json"));
    }

    @Override
    public JsonNode apply(JsonNode target, byte[] patch) {
        JsonNode patchNode;
        try {
            patchNode = objectMapper.readTree(patch);
        } catch (IOException e) {
            throw ApiException.badRequest("The patch is not valid JSON");
        }
        if (!patchNode.isObject()) {
            throw ApiException.badRequest("A merge patch must be a JSON object");
        }
        return merge(target, patchNode);
    }

    /** null removes a field, objects are merged, and anything else (arrays included) replaces the old value. */
    static JsonNode merge(JsonNode target, JsonNode patch) {
        if (!patch.isObject()) {
            return patch;
        }
        ObjectNode result = target != null && target.isObject()
                ? (ObjectNode) target : JsonNodeFactory.instance.objectNode();
        patch.fields().forEachRemaining(field -> {
            if (field.getValue().isNull()) {
                result.remove(field.getKey());
            } else {
                result.set(field.getKey(), merge(result.get(field.getKey()), field.getValue()));
            }
        });
        return result;
    }
}
