package com.somirk.platform.core.file;

import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {
    private final ObjectStorage storage;

    public FileController(ObjectStorage storage) {
        this.storage = storage;
    }

    @PostMapping
    @PreAuthorize("@permission.check('file:upload')")
    ApiResponse<ObjectStorage.StoredObject> upload(@RequestParam("file") MultipartFile file) throws Exception {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        if (file.getSize() > 20L * 1024 * 1024) {
            throw new IllegalArgumentException("首期单文件大小不能超过 20MB");
        }
        var contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        return ApiResponse.ok(storage.put(file.getOriginalFilename(), contentType, file.getSize(), file.getInputStream()), TraceId.current());
    }
}

