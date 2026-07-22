package com.somirk.platform.core.file.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record FileUploadRequest(
        @Size(max = 255, message = "文件名长度不能超过255")
        String name,
        @Min(value = 0, message = "文件大小不能为负数")
        Long size,
        @Size(max = 128, message = "MIME 类型长度不能超过128")
        String mimeType,
        @Size(max = 64, message = "分组 ID 长度不能超过64")
        String groupId) {
}
