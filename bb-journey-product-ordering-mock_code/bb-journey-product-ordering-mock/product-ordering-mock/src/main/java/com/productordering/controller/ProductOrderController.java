package com.productordering.controller;

import com.productordering.exception.ApiException;
import com.productordering.handler.patch.XmlCodec;
import com.productordering.model.ProductOrder;
import com.productordering.model.ProductOrderState;
import com.productordering.service.Page;
import com.productordering.service.ProductOrderFilter;
import com.productordering.service.ProductOrderService;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/productOrder")
@RequiredArgsConstructor
public class ProductOrderController {

    private static final String JSON = "application/json";
    private static final String MERGE_PATCH = "application/merge-patch+json";
    private static final String JSON_PATCH = "application/json-patch+json";
    private static final String JSON_PATCH_QUERY = "application/json-patch-query+json";
    private static final String XML = "application/xml";

    private final ProductOrderService service;
    private final FieldSelector fieldSelector;

    /** latestVersion is accepted but has no effect: the service keeps one version of each order. */
    @GetMapping(produces = JSON)
    public ResponseEntity<List<JsonNode>> list(
            @RequestParam(name = "fields", required = false) String fields,
            @RequestParam(name = "offset", required = false) Integer offset,
            @RequestParam(name = "limit", required = false) Integer limit,
            @RequestParam(name = "creationDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime creationDate,
            @RequestParam(name = "latestVersion", required = false) String latestVersion,
            @RequestParam(name = "billingAccountId", required = false) String billingAccountId,
            @RequestParam(name = "CSAId", required = false) String csaId,
            @RequestParam(name = "CUGId", required = false) String cugId,
            @RequestParam(name = "solutionIdentificationNumber", required = false) String solutionId,
            @RequestParam(name = "state", required = false) List<String> state) {

        ProductOrderFilter filter = new ProductOrderFilter(
                creationDate, billingAccountId, csaId, cugId, solutionId, parseStates(state));
        Page<ProductOrder> page = service.list(filter, offset, limit);
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(page.total()))
                .header("X-Result-Count", String.valueOf(page.items().size()))
                .body(page.items().stream().map(order -> fieldSelector.select(order, fields)).toList());
    }

    /** requestedCompletionDate is accepted but has no effect on this read. */
    @GetMapping(value = "/{id}", produces = JSON)
    public JsonNode get(@PathVariable("id") String id,
                        @RequestParam(name = "fields", required = false) String fields,
                        @RequestParam(name = "requestedCompletionDate", required = false) String completionDate) {
        return fieldSelector.select(service.get(id), fields);
    }

    @PostMapping(consumes = JSON, produces = JSON)
    public ResponseEntity<JsonNode> create(@RequestBody ProductOrder order,
                                           @RequestParam(name = "fields", required = false) String fields) {
        ProductOrder created = service.create(order);
        return ResponseEntity.created(URI.create(created.getHref())).body(fieldSelector.select(created, fields));
    }

    /**
     * One endpoint for all five patch formats. The service picks the matching
     * PatchHandler from the Content-Type header.
     */
    @PatchMapping(value = "/{id}",
            consumes = {JSON, MERGE_PATCH, JSON_PATCH, JSON_PATCH_QUERY, XML},
            produces = {JSON, MERGE_PATCH, JSON_PATCH, JSON_PATCH_QUERY, XML})
    public ResponseEntity<?> patch(@PathVariable("id") String id,
                                   @RequestHeader(HttpHeaders.CONTENT_TYPE) MediaType contentType,
                                   @RequestHeader(name = HttpHeaders.ACCEPT, required = false) String accept,
                                   @RequestParam(name = "fields", required = false) String fields,
                                   @RequestBody byte[] patch) {
        JsonNode body = fieldSelector.select(service.patch(id, contentType, patch), fields);
        MediaType responseType = responseType(contentType, accept);
        ResponseEntity.BodyBuilder response = ResponseEntity.ok().contentType(responseType);
        return responseType.equals(MediaType.APPLICATION_XML)
                ? response.body(XmlCodec.write("ProductOrder", body))
                : response.body(body);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Uses the type named in Accept; otherwise answers XML with XML and everything else with JSON. */
    private static MediaType responseType(MediaType contentType, String accept) {
        List<MediaType> accepted = MediaType.parseMediaTypes(accept).stream()
                .sorted(Comparator.comparingDouble(MediaType::getQualityValue).reversed())
                .toList();
        for (MediaType type : accepted) {
            if (type.isWildcardType() || type.isWildcardSubtype()) {
                break;
            }
            for (String supported : List.of(JSON, MERGE_PATCH, JSON_PATCH, JSON_PATCH_QUERY, XML)) {
                if (type.includes(MediaType.parseMediaType(supported))) {
                    return MediaType.parseMediaType(supported);
                }
            }
        }
        return MediaType.APPLICATION_XML.includes(contentType)
                ? MediaType.APPLICATION_XML : MediaType.APPLICATION_JSON;
    }

    private static List<ProductOrderState> parseStates(List<String> values) {
        if (values == null) {
            return List.of();
        }
        try {
            return values.stream().map(ProductOrderState::fromValue).toList();
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest(e.getMessage());
        }
    }
}
