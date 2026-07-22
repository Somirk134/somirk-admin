package com.somirk.platform.shared.api;

import java.util.List;

/**
 * 统一分页结果：records + total，可选 page / pageSize。
 */
public record PageResult<T>(List<T> records, long total, Integer page, Integer pageSize) {
    public static <T> PageResult<T> of(List<T> records, long total) {
        return new PageResult<>(records, total, null, null);
    }

    public static <T> PageResult<T> of(List<T> records, long total, int page, int pageSize) {
        return new PageResult<>(records, total, page, pageSize);
    }
}
