package com.somirk.platform.core.file;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.file.config.FileStorageProperties;
import com.somirk.platform.core.file.entity.SysFile;
import com.somirk.platform.core.file.mapper.SysFileMapper;
import com.somirk.platform.core.file.model.FileItemView;
import com.somirk.platform.core.file.model.FilePageResult;
import com.somirk.platform.core.file.model.FileUploadRequest;
import com.somirk.platform.core.file.model.FileUploadResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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

    public FileService(SysFileMapper fileMapper, FileStorageProperties properties) {
        this.fileMapper = fileMapper;
        this.properties = properties;
    }

    public List<FileItemView> list() {
        return fileMapper.selectListByQuery(QueryWrapper.create().orderBy("created_at", false)).stream()
                .map(this::toView)
                .toList();
    }

    public FilePageResult page(Integer page, Integer pageSize, String groupId, String fileCategory, String originalName) {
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
        return new FilePageResult(records, total);
    }

    @Transactional
    public FileUploadResult upload(FileUploadRequest request) {
        String name = request == null || request.name() == null || request.name().isBlank()
                ? "未命名文件"
                : request.name().trim();
        long size = request == null || request.size() == null ? 0L : request.size();
        String mimeType = request == null || request.mimeType() == null || request.mimeType().isBlank()
                ? "application/octet-stream"
                : request.mimeType();
        String groupId = request == null || request.groupId() == null || request.groupId().isBlank()
                ? null
                : request.groupId();

        UUID id = UUID.randomUUID();
        String url = storeLocalPlaceholder(id, name, mimeType);

        var row = new SysFile();
        row.setId(id);
        row.setName(name);
        row.setUrl(url);
        row.setSize(size);
        row.setStorageType("local");
        row.setGroupId(groupId);
        row.setMimeType(mimeType);
        row.setCreatedAt(Instant.now());
        fileMapper.insert(row);
        return new FileUploadResult(id.toString(), url);
    }

    public void rename(UUID id, String name) {
        var row = require(id);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("文件名不能为空");
        }
        row.setName(name.trim());
        fileMapper.update(row);
    }

    public void remove(UUID id) {
        fileMapper.deleteById(id);
    }

    @Transactional
    public void removeBatch(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (String id : ids) {
            fileMapper.deleteById(UUID.fromString(id));
        }
    }

    @Transactional
    public void moveToGroup(List<String> ids, String groupId) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        String target = groupId == null || groupId.isBlank() ? null : groupId;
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
            throw new IllegalArgumentException("文件不存在");
        }
        return row;
    }

    private String storeLocalPlaceholder(UUID id, String name, String mimeType) {
        try {
            Path dir = Path.of(properties.getUploadDir()).toAbsolutePath().normalize().resolve(id.toString());
            Files.createDirectories(dir);
            Path file = dir.resolve(sanitize(name));
            byte[] content = mimeType != null && mimeType.startsWith("text/")
                    ? ("uploaded:" + name).getBytes(StandardCharsets.UTF_8)
                    : new byte[0];
            Files.write(file, content);
            return "/uploads/" + id + "/" + file.getFileName();
        } catch (IOException e) {
            throw new IllegalStateException("本地存储失败");
        }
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

    private static String formatTime(Instant instant) {
        if (instant == null) {
            return "";
        }
        return TIME_FMT.format(instant.atZone(ZONE));
    }
}
