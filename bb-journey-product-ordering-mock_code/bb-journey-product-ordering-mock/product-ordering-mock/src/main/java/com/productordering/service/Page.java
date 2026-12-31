package com.productordering.service;

import com.productordering.exception.ApiException;

import java.util.List;

/** One page of results plus the total number of matches. */
public record Page<T>(List<T> items, int total) {

    private static final int DEFAULT_LIMIT = 100;

    public static <T> Page<T> of(List<T> all, Integer offset, Integer limit) {
        int from = offset == null ? 0 : offset;
        int size = limit == null ? DEFAULT_LIMIT : limit;
        if (from < 0 || size < 0) {
            throw ApiException.badRequest("offset and limit must not be negative");
        }
        return new Page<>(all.stream().skip(from).limit(size).toList(), all.size());
    }
}
