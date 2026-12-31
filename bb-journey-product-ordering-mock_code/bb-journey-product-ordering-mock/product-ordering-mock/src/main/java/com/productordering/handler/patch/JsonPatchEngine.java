package com.productordering.handler.patch;

import com.productordering.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The RFC 6902 operations, shared by the JSON Patch and JSON Patch Query handlers. */
final class JsonPatchEngine {

    /** Turns the text of a path into one or more pointers in the document. */
    interface PathResolver {
        List<List<String>> resolve(JsonNode document, String path);
    }

    private JsonPatchEngine() {
    }

    static JsonNode apply(ObjectMapper mapper, JsonNode document, byte[] patch, PathResolver resolver) {
        JsonNode operations;
        try {
            operations = mapper.readTree(patch);
        } catch (IOException e) {
            throw ApiException.badRequest("The patch is not valid JSON");
        }
        if (!operations.isArray()) {
            throw ApiException.badRequest("A JSON Patch must be an array of operations");
        }
        for (JsonNode operation : operations) {
            applyOperation(document, operation, resolver);
        }
        return document;
    }

    private static void applyOperation(JsonNode document, JsonNode operation, PathResolver resolver) {
        String op = text(operation, "op");
        String path = text(operation, "path");
        switch (op) {
            case "add" -> {
                JsonNode value = value(operation);
                inReverse(resolver.resolve(document, path)).forEach(p -> add(document, p, value.deepCopy()));
            }
            // Reverse order, so removing one element does not shift the others
            case "remove" -> inReverse(resolver.resolve(document, path)).forEach(p -> remove(document, p));
            case "replace" -> {
                JsonNode value = value(operation);
                resolver.resolve(document, path).forEach(p -> replace(document, p, value.deepCopy()));
            }
            case "test" -> {
                JsonNode expected = value(operation);
                for (List<String> pointer : resolver.resolve(document, path)) {
                    if (!get(document, pointer).equals(JsonPatchEngine::compare, expected)) {
                        throw ApiException.conflict("Test failed for path " + path);
                    }
                }
            }
            case "copy" -> {
                JsonNode value = get(document, single(resolver, document, text(operation, "from"))).deepCopy();
                add(document, single(resolver, document, path), value);
            }
            case "move" -> {
                List<String> from = single(resolver, document, text(operation, "from"));
                List<String> to = single(resolver, document, path);
                if (to.size() > from.size() && to.subList(0, from.size()).equals(from)) {
                    throw ApiException.badRequest("Cannot move a value into itself");
                }
                add(document, to, remove(document, from));
            }
            default -> throw ApiException.badRequest("Unknown op '" + op + "'");
        }
    }

    static List<String> parsePointer(String path) {
        if (!path.startsWith("/")) {
            throw ApiException.badRequest("Path must start with '/': " + path);
        }
        List<String> segments = new ArrayList<>();
        for (String segment : path.substring(1).split("/", -1)) {
            segments.add(segment.replace("~1", "/").replace("~0", "~"));
        }
        return segments;
    }

    private static JsonNode get(JsonNode document, List<String> pointer) {
        JsonNode node = document;
        for (String segment : pointer) {
            JsonNode child = node.isArray()
                    ? node.get(index(segment, node.size() - 1, pointer)) : node.get(segment);
            if (child == null) {
                throw missing(pointer);
            }
            node = child;
        }
        return node;
    }

    private static void add(JsonNode document, List<String> pointer, JsonNode value) {
        JsonNode parent = parent(document, pointer);
        String last = last(pointer);
        if (parent instanceof ArrayNode array) {
            array.insert(last.equals("-") ? array.size() : index(last, array.size(), pointer), value);
        } else if (parent instanceof ObjectNode object) {
            object.set(last, value);
        } else {
            throw missing(pointer);
        }
    }

    private static JsonNode remove(JsonNode document, List<String> pointer) {
        JsonNode removed = get(document, pointer);
        if (parent(document, pointer) instanceof ArrayNode array) {
            array.remove(Integer.parseInt(last(pointer)));
        } else {
            ((ObjectNode) parent(document, pointer)).remove(last(pointer));
        }
        return removed;
    }

    private static void replace(JsonNode document, List<String> pointer, JsonNode value) {
        get(document, pointer);
        if (parent(document, pointer) instanceof ArrayNode array) {
            array.set(Integer.parseInt(last(pointer)), value);
        } else {
            ((ObjectNode) parent(document, pointer)).set(last(pointer), value);
        }
    }

    private static JsonNode parent(JsonNode document, List<String> pointer) {
        return get(document, pointer.subList(0, pointer.size() - 1));
    }

    private static String last(List<String> pointer) {
        return pointer.get(pointer.size() - 1);
    }

    private static int index(String segment, int max, List<String> pointer) {
        if (!segment.matches("0|[1-9]\\d{0,8}") || Integer.parseInt(segment) > max) {
            throw missing(pointer);
        }
        return Integer.parseInt(segment);
    }

    private static List<String> single(PathResolver resolver, JsonNode document, String path) {
        List<List<String>> pointers = resolver.resolve(document, path);
        if (pointers.size() != 1) {
            throw ApiException.badRequest("move and copy need paths that match exactly one value: " + path);
        }
        return pointers.get(0);
    }

    private static List<List<String>> inReverse(List<List<String>> pointers) {
        List<List<String>> reversed = new ArrayList<>(pointers);
        Collections.reverse(reversed);
        return reversed;
    }

    /** Numbers are compared by value, so 1 equals 1.0. */
    private static int compare(JsonNode a, JsonNode b) {
        if (a.isNumber() && b.isNumber()) {
            return a.decimalValue().compareTo(b.decimalValue());
        }
        return a.equals(b) ? 0 : 1;
    }

    private static String text(JsonNode operation, String field) {
        JsonNode node = operation.get(field);
        if (node == null || !node.isTextual()) {
            throw ApiException.badRequest("Every operation needs a text '" + field + "' where its op requires one");
        }
        return node.asText();
    }

    private static JsonNode value(JsonNode operation) {
        JsonNode node = operation.get("value");
        if (node == null) {
            throw ApiException.badRequest("add, replace and test need a 'value'");
        }
        return node;
    }

    private static ApiException missing(List<String> pointer) {
        return ApiException.badRequest("Path /" + String.join("/", pointer) + " does not exist");
    }
}
