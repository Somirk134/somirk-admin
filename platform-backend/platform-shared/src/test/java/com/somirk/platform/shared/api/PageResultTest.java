package com.somirk.platform.shared.api;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PageResultTest {
    @Test
    void ofWithoutPageMeta() {
        var result = PageResult.of(List.of("a", "b"), 2);
        assertEquals(List.of("a", "b"), result.records());
        assertEquals(2, result.total());
        assertNull(result.page());
        assertNull(result.pageSize());
    }

    @Test
    void ofWithPageMeta() {
        var result = PageResult.of(List.of("a"), 10, 2, 5);
        assertEquals(1, result.records().size());
        assertEquals(10, result.total());
        assertEquals(2, result.page());
        assertEquals(5, result.pageSize());
    }
}
