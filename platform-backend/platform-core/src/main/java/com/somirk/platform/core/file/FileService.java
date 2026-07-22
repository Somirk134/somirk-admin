package com.somirk.platform.core.file;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.file.config.FileStorageProperties;
import com.somirk.platform.core.file.entity.SysFile;
import com.somirk.platform.core.file.mapper.SysFileMapper;
import com.somirk.platform.core.file.model.FileItemView;
import com.somirk.platform.core.file.model.FileUploadRequest;
import com.somirk.platform.core.file.model.FileUploadResult;
import com.somirk.platform.core.file.storage.ObjectStorageFactory;
import com.somirk.platform.shared.api.ApiExceptions;
import com.somirk.platform.shared.api.BusinessException;
import com.somirk.platform.shared.api.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class FileService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysFileMapper fileMapper;
    private final FileStorageProperties properties;
    private final ObjectStorageFactory storageFactory;

    public FileService(
            SysFileMapper fileMapper,
            FileStorageProperties properties,
            ObjectStorageFactory storageFactory) {
        this.fileMapper = fileMapper;
        this.properties = properties;
        this.storageFactory = storageFactory;
    }

    public List<FileItemView> list() {
        return fileMapper.selectListByQuery(QueryWrapper.create().orderBy("created_at", false)).stream()
                .map(this::toView)
                .toList();
    }

    public PageResult<FileItemView> page(Integer page, Integer pageSize, String groupId, String fileCategory, String originalName) {
        int p = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 10 : pageSize;
        var rows = fileMapper.selectListByQuery(QueryWrapper.create().orderBy("created_at", false)).stream()
                .filter(file -> matchGroup(file, groupId))
                .filter(file -> matchCategory(file.getMimeType(), fileCategory))
                .filter(file -> matchName(file.getName(), originalName))
                .toList();
        long total = rows.size();
        int from = Math.min((p - 1) * size, rows.size());
        int to = Math.min(from + size, rows.size());
        var records = rows.subList(from, to).stream().map(this::toView).toList();
        return PageResult.of(records, total, p, size);
    }

    @Transactional
    public FileUploadResult upload(MultipartFile file, String groupId) {
        if (file == null || file.isEmpty()) {
            throw ApiExceptions.badRequest("请选择文件");
        }
        try {
            UUID id = UUID.randomUUID();
            String name = file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()
                    ? "未命名文件" : file.getOriginalFilename();
            String mime = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
            var settings = storageFactory.settings();
            settings.validateUpload(name, file.getSize());
            String objectKey = id + "/" + sanitize(name);
            var storage = storageFactory.master();
            var stored = storage.put(file.getInputStream(), file.getSize(), mime, objectKey);

            var row = new SysFile();
            row.setId(id);
            row.setName(name);
            row.setUrl(stored.url());
            row.setSize(file.getSize());
            row.setStorageType(settings.provider());
            row.setGroupId(blankToNull(groupId));
            row.setMimeType(mime);
            row.setObjectKey(objectKey);
            row.setCreatedAt(Instant.now());
            fileMapper.insert(row);
            return new FileUploadResult(id.toString(), stored.url());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw ApiExceptions.conflict("文件上传失败: " + e.getMessage());
        }
    }

    /** 兼容旧 JSON 元数据上传：写入占位内容到主存储 */
    @Transactional
    public FileUploadResult upload(FileUploadRequest request) {
        String name = request == null || request.name() == null || request.name().isBlank()
                ? "未命名文件" : request.name().trim();
        long size = request == null || request.size() == null ? 0L : request.size();
        String mimeType = request == null || request.mimeType() == null || request.mimeType().isBlank()
                ? "application/octet-stream" : request.mimeType();
        var settings = storageFactory.settings();
        settings.validateUpload(name, size);
        byte[] content = mimeType.startsWith("text/")
                ? ("uploaded:" + name).getBytes(StandardCharsets.UTF_8)
                : new byte[Math.max(0, (int) Math.min(size, 1024))];
        try {
            UUID id = UUID.randomUUID();
            String objectKey = id + "/" + sanitize(name);
            var storage = storageFactory.master();
            var stored = storage.put(new ByteArrayInputStream(content), content.length, mimeType, objectKey);
            var row = new SysFile();
            row.setId(id);
            row.setName(name);
            row.setUrl(stored.url());
            row.setSize(size);
            row.setStorageType(settings.provider());
            row.setGroupId(request == null ? null : blankToNull(request.groupId()));
            row.setMimeType(mimeType);
            row.setObjectKey(objectKey);
            row.setCreatedAt(Instant.now());
            fileMapper.insert(row);
            return new FileUploadResult(id.toString(), stored.url());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw ApiExceptions.conflict("文件上传失败: " + e.getMessage());
        }
    }

    public void rename(UUID id, String name) {
        var row = require(id);
        if (name == null || name.isBlank()) {
            throw ApiExceptions.badRequest("文件名不能为空");
        }
        row.setName(name.trim());
        fileMapper.update(row);
    }

    public void remove(UUID id) {
        var row = fileMapper.selectOneById(id);
        if (row != null && row.getObjectKey() != null && !row.getObjectKey().isBlank()) {
            try {
                storageFactory.master().delete(row.getObjectKey());
            } catch (Exception ignored) {
            }
        }
        fileMapper.deleteById(id);
    }

    @Transactional
    public void removeBatch(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (String id : ids) {
            remove(UUID.fromString(id));
        }
    }

    @Transactional
    public void moveToGroup(List<String> ids, String groupId) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        String target = blankToNull(groupId);
        for (String id : ids) {
            var row = fileMapper.selectOneById(UUID.fromString(id));
            if (row != null) {
                row.setGroupId(target);
                fileMapper.update(row);
            }
        }
    }

    private SysFile require(UUID id) {
        var row = fileMapper.selectOneById(id);
        if (row == null) {
            throw ApiExceptions.notFound("文件不存在");
        }
        return row;
    }

    private FileItemView toView(SysFile row) {
        return new FileItemView(
                row.getId().toString(),
                row.getName(),
                row.getUrl(),
                row.getSize(),
                row.getStorageType(),
                formatTime(row.getCreatedAt()),
                row.getGroupId(),
                row.getMimeType());
    }

    private static boolean matchGroup(SysFile file, String groupId) {
        if (groupId == null || groupId.isBlank() || "all".equals(groupId)) {
            return true;
        }
        if ("ungrouped".equals(groupId)) {
            return file.getGroupId() == null || file.getGroupId().isBlank();
        }
        return groupId.equals(file.getGroupId());
    }

    private static boolean matchCategory(String mimeType, String category) {
        if (category == null || category.isBlank() || "all".equals(category)) {
            return true;
        }
        String type = mimeType == null ? "" : mimeType;
        if ("image".equals(category)) {
            return type.startsWith("image/");
        }
        if ("video".equals(category)) {
            return type.startsWith("video/");
        }
        return !type.startsWith("image/") && !type.startsWith("video/");
    }

    private static boolean matchName(String name, String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return true;
        }
        return name != null && name.contains(originalName);
    }

    private static String sanitize(String name) {
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        return cleaned.isBlank() ? "file" : cleaned;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static String formatTime(Instant instant) {
        if (instant == null) {
            return "";
        }
        return TIME_FMT.format(instant.atZone(ZONE));
    }
}
