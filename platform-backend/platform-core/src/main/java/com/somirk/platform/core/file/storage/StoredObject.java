package com.somirk.platform.core.file.storage;

public record StoredObject(String objectKey, String url, long size, String contentType) {
}
