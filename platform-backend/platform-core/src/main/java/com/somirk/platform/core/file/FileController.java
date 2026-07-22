package com.somirk.platform.core.file;

import com.somirk.platform.core.file.model.FileIdsRequest;
import com.somirk.platform.core.file.model.FileItemView;
import com.somirk.platform.core.file.model.FileMoveRequest;
import com.somirk.platform.shared.api.PageResult;
import com.somirk.platform.core.file.model.FileRenameRequest;
import com.somirk.platform.core.file.model.FileUploadRequest;
import com.somirk.platform.core.file.model.FileUploadResult;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {
    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @GetMapping
    @PreAuthorize("@permission.check('system:file:list')")
    List<FileItemView> list() {
        return fileService.list();
    }

    @GetMapping("/page")
    @PreAuthorize("@permission.check('system:file:list')")
    PageResult<FileItemView> page(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String groupId,
            @RequestParam(required = false) String fileCategory,
            @RequestParam(required = false) String originalName) {
        return fileService.page(page, pageSize, groupId, fileCategory, originalName);
    }

    @PostMapping(value = "/upload", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@permission.check('system:file:upload')")
    FileUploadResult uploadMultipart(
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file,
            @RequestParam(required = false) String groupId) {
        return fileService.upload(file, groupId);
    }

    @PostMapping(value = "/upload", consumes = org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("@permission.check('system:file:upload')")
    FileUploadResult upload(@RequestBody FileUploadRequest request) {
        return fileService.upload(request);
    }

    @PutMapping("/{id}/rename")
    @PreAuthorize("@permission.check('system:file:upload')")
    void rename(@PathVariable UUID id, @RequestBody FileRenameRequest request) {
        fileService.rename(id, request == null ? null : request.name());
        
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('system:file:delete')")
    void remove(@PathVariable UUID id) {
        fileService.remove(id);
        
    }

    @PostMapping("/batch-delete")
    @PreAuthorize("@permission.check('system:file:delete')")
    void removeBatch(@RequestBody FileIdsRequest request) {
        fileService.removeBatch(request == null ? List.of() : request.ids());
        
    }

    @PostMapping("/move")
    @PreAuthorize("@permission.check('system:file:upload')")
    void move(@RequestBody FileMoveRequest request) {
        fileService.moveToGroup(
                request == null ? List.of() : request.ids(),
                request == null ? null : request.groupId());
        
    }
}
