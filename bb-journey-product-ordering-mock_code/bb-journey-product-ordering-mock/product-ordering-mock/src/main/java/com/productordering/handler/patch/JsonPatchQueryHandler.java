package com.productordering.handler.patch;

import com.productordering.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * TM Forum's JSON Patch Query. It works like JSON Patch, but array elements are
 * chosen by a filter instead of an index:
 * <pre>/productOrderItem/billingAccount/id?productOrderItem.id=120</pre>
 * All conditions joined with &amp; must match. The JSONPath variant ($...) is not supported.
 */
@Component
@RequiredArgsConstructor
public class JsonPatchQueryHandler implements PatchHandler {

    private final ObjectMapper objectMapper;

    @Override
    public List<MediaType> supportedTypes() {
        return List.of(MediaType.parseMediaType("application/json-patch-query+json"));
    }

    @Override
    public JsonNode apply(JsonNode target, byte[] patch) {
        return JsonPatchEngine.apply(objectMapper, target, patch, JsonPatchQueryHandler::resolve);
    }

    /** Turns a path with a filter into the concrete pointers it matches. */
    static List<List<String>> resolve(JsonNode document, String path) {
        int queryStart = path.indexOf('?');
        if (queryStart < 0) {
            return List.of(JsonPatchEngine.parsePointer(path));
        }
        List<String> segments = JsonPatchEngine.parsePointer(path.substring(0, queryStart));
        Map<String, String> conditions = parseConditions(path.substring(queryStart + 1));

        Set<String> usedConditions = new HashSet<>();
        List<List<String>> matches = new ArrayList<>();
        walk(document, segments, 0, "", conditions, usedConditions, new ArrayList<>(), matches);
        // Never ignore a condition: a typo would otherwise change every element
        if (!usedConditions.containsAll(conditions.keySet())) {
            throw ApiException.badRequest("Every condition must filter a list in the path: " + path);
        }
        if (matches.isEmpty()) {
            throw ApiException.badRequest("Nothing matches path " + path);
        }
        return matches;
    }

    private static void walk(JsonNode node, List<String> segments, int position, String name,
                             Map<String, String> conditions, Set<String> usedConditions,
                             List<String> pointer, List<List<String>> matches) {
        boolean atEnd = position == segments.size();
        if (node != null && node.isArray() && filtersArray(name, conditions)
                && (atEnd || !isIndex(segments.get(position)))) {
            conditions.keySet().stream().filter(key -> key.startsWith(name + ".")).forEach(usedConditions::add);
            for (int i = 0; i < node.size(); i++) {
                if (elementMatches(node.get(i), name, conditions)) {
                    walk(node.get(i), segments, position, name, conditions, usedConditions,
                            append(pointer, String.valueOf(i)), matches);
                }
            }
            return;
        }
        if (atEnd) {
            matches.add(pointer);
            return;
        }
        String segment = segments.get(position);
        boolean last = position == segments.size() - 1;
        JsonNode child = node == null ? null
                : node.isArray() && segment.matches("\\d{1,9}") ? node.get(Integer.parseInt(segment)) : node.get(segment);
        if (child == null && !last) {
            return;
        }
        // Indexes are not part of the dotted name used in conditions
        String childName = isIndex(segment) ? name : name.isEmpty() ? segment : name + "." + segment;
        walk(child, segments, position + 1, childName, conditions, usedConditions, append(pointer, segment), matches);
    }

    private static boolean filtersArray(String name, Map<String, String> conditions) {
        return conditions.keySet().stream().anyMatch(key -> key.startsWith(name + "."));
    }

    private static boolean elementMatches(JsonNode element, String name, Map<String, String> conditions) {
        return conditions.entrySet().stream()
                .filter(c -> c.getKey().startsWith(name + "."))
                .allMatch(c -> hasValue(element, c.getKey().substring(name.length() + 1).split("\\."), 0, c.getValue()));
    }

    private static boolean hasValue(JsonNode node, String[] names, int position, String expected) {
        if (node == null) {
            return false;
        }
        if (node.isArray()) {
            for (JsonNode element : node) {
                if (hasValue(element, names, position, expected)) {
                    return true;
                }
            }
            return false;
        }
        return position == names.length
                ? node.isValueNode() && node.asText().equals(expected)
                : hasValue(node.get(names[position]), names, position + 1, expected);
    }

    private static Map<String, String> parseConditions(String query) {
        Map<String, String> conditions = new LinkedHashMap<>();
        for (String condition : query.split("&")) {
            int equals = condition.indexOf('=');
            if (equals < 1) {
                throw ApiException.badRequest("Invalid condition '" + condition + "'");
            }
            conditions.put(decode(condition.substring(0, equals)), decode(condition.substring(equals + 1)));
        }
        return conditions;
    }

    private static String decode(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Invalid encoding in '" + value + "'");
        }
    }

    private static boolean isIndex(String segment) {
        return segment.equals("-") || segment.matches("\\d+");
    }

    private static List<String> append(List<String> pointer, String segment) {
        List<String> result = new ArrayList<>(pointer);
        result.add(segment);
        return result;
    }
}
