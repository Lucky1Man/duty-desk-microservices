package com.dutydesk.identity.web;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Body of every list endpoint. {@code page} starts at 0. */
public record PageResponse<T>(List<T> items, int page, int pageSize, long totalItems, int totalPages) {

    public static final int DEFAULT_PAGE_SIZE = 50;
    public static final int MAX_PAGE_SIZE = 200;

    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    /** Checks the paging parameters: page >= 0 and 1 <= pageSize <= 200. */
    public static void validate(int page, int pageSize) {
        if (page < 0) {
            throw ApiException.invalid("page", "must be greater than or equal to 0");
        }
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw ApiException.invalid("pageSize", "must be between 1 and " + MAX_PAGE_SIZE);
        }
    }
}
