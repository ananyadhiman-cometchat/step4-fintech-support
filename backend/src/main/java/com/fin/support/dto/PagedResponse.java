package com.fin.support.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PagedResponse<T> {
    private List<T> data;
    private Pagination pagination;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Pagination {
        private int page;
        private int limit;
        private long total;
    }

    public static <T> PagedResponse<T> of(List<T> data, int page, int limit, long total) {
        return PagedResponse.<T>builder()
                .data(data)
                .pagination(Pagination.builder().page(page).limit(limit).total(total).build())
                .build();
    }
}
