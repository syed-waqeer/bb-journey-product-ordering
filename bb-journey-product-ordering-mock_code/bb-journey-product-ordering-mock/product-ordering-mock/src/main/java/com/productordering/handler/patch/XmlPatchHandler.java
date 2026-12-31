package com.productordering.handler.patch;

import com.productordering.exception.ApiException;
import com.productordering.model.ProductOrder;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * XML with merge-patch rules: elements that are sent replace the old value and
 * everything else stays. An element with xsi:nil="true" removes the field.
 */
@Component
public class XmlPatchHandler implements PatchHandler {

    private final ObjectMapper objectMapper;

    public XmlPatchHandler(ObjectMapper objectMapper) {
        // XML cannot tell a one-element list from a single value; the Java model can
        this.objectMapper = objectMapper.copy().enable(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY);
    }

    @Override
    public List<MediaType> supportedTypes() {
        return List.of(MediaType.APPLICATION_XML);
    }

    @Override
    public JsonNode apply(JsonNode target, byte[] patch) {
        JsonNode merged = MergePatchHandler.merge(target, XmlCodec.read("ProductOrder", patch));
        try {
            // The round trip restores lists, numbers and booleans from the plain XML text
            return objectMapper.valueToTree(objectMapper.treeToValue(merged, ProductOrder.class));
        } catch (JsonProcessingException e) {
            throw ApiException.badRequest("The patch gives an invalid ProductOrder: " + e.getOriginalMessage());
        }
    }
}
