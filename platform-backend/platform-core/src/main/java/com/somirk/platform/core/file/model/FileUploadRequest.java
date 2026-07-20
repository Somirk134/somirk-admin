package com.somirk.platform.core.file.model;

public record FileUploadRequest(String name, Long size, String mimeType, String groupId) {
}
