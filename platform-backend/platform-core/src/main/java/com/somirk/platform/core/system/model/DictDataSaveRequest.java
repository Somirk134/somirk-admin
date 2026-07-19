package com.somirk.platform.core.system.model;

public record DictDataSaveRequest(String typeCode, String label, String value, int sort, String status, String remark) {
}
