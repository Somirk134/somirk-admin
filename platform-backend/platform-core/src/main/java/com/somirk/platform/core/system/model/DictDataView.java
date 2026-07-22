package com.somirk.platform.core.system.model;

public record DictDataView(
        String id,
        String typeCode,
        String label,
        String value,
        int sort,
        String status,
        String remark) {
}
