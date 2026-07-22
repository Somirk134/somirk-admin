package com.somirk.platform.core.file;

import com.somirk.platform.shared.api.ApiExceptions;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.file.entity.SysFileConfig;
import com.somirk.platform.core.file.mapper.SysFileConfigMapper;
import com.somirk.platform.core.file.model.FileConfigItemView;
import com.somirk.platform.core.file.model.FileConfigSaveRequest;
import com.somirk.platform.core.file.model.FileConfigTestView;
import com.somirk.platform.core.file.storage.ObjectStorageFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class FileConfigService {
    private final SysFileConfigMapper fileConfigMapper;
    private final ObjectStorageFactory storageFactory;

    public FileConfigService(SysFileConfigMapper fileConfigMapper, ObjectStorageFactory storageFactory) {
        this.fileConfigMapper = fileConfigMapper;
        this.storageFactory = storageFactory;
    }

    public List<FileConfigItemView> list() {
        return fileConfigMapper.selectListByQuery(QueryWrapper.create().orderBy("created_at", true)).stream()
                .map(this::toView)
                .toList();
    }

    public String create(FileConfigSaveRequest body) {
        if (body == null || body.name() == null || body.name().isBlank()) {
            throw ApiExceptions.badRequest("配置名称不能为空");
        }
        var row = new SysFileConfig();
        row.setId(UUID.randomUUID());
        applyBody(row, body);
        row.setMaster(false);
        fileConfigMapper.insert(row);
        return row.getId().toString();
    }

    public void update(UUID id, FileConfigSaveRequest body) {
        var row = require(id);
        applyBody(row, body);
        fileConfigMapper.update(row);
    }

    public void remove(UUID id) {
        fileConfigMapper.deleteById(id);
    }

    @Transactional
    public void setMaster(UUID id) {
        require(id);
        var all = fileConfigMapper.selectAll();
        for (var row : all) {
            row.setMaster(row.getId().equals(id));
            fileConfigMapper.update(row);
        }
    }

    public FileConfigTestView test(UUID id) {
        try {
            storageFactory.fromId(id).testConnection();
            var row = require(id);
            return new FileConfigTestView(true, "连接成功（" + row.getStorageType() + "）");
        } catch (Exception e) {
            return new FileConfigTestView(false, e.getMessage() == null ? "连接失败" : e.getMessage());
        }
    }

    private SysFileConfig require(UUID id) {
        var row = fileConfigMapper.selectOneById(id);
        if (row == null) {
            throw ApiExceptions.notFound("文件存储配置不存在");
        }
        return row;
    }

    private void applyBody(SysFileConfig row, FileConfigSaveRequest body) {
        if (body == null) {
            return;
        }
        if (body.name() != null) {
            row.setName(body.name());
        }
        if (body.storageType() != null) {
            row.setStorageType(body.storageType());
        }
        if (body.endpoint() != null) {
            row.setEndpoint(body.endpoint());
        }
        if (body.bucket() != null) {
            row.setBucket(body.bucket());
        }
        if (body.accessKey() != null) {
            row.setAccessKey(body.accessKey());
        }
        if (body.secretKey() != null) {
            row.setSecretKey(body.secretKey());
        }
        if (body.region() != null) {
            row.setRegion(body.region());
        }
        if (body.domain() != null) {
            row.setDomain(body.domain());
        }
        if (body.remark() != null) {
            row.setRemark(body.remark());
        }
        if (row.getName() == null) row.setName("");
        if (row.getStorageType() == null) row.setStorageType("local");
        if (row.getEndpoint() == null) row.setEndpoint("");
        if (row.getBucket() == null) row.setBucket("");
        if (row.getAccessKey() == null) row.setAccessKey("");
        if (row.getSecretKey() == null) row.setSecretKey("");
        if (row.getRegion() == null) row.setRegion("");
        if (row.getDomain() == null) row.setDomain("");
        if (row.getRemark() == null) row.setRemark("");
    }

    private FileConfigItemView toView(SysFileConfig row) {
        return new FileConfigItemView(
                row.getId().toString(),
                nullToEmpty(row.getName()),
                nullToEmpty(row.getStorageType()),
                row.isMaster(),
                nullToEmpty(row.getEndpoint()),
                nullToEmpty(row.getBucket()),
                nullToEmpty(row.getAccessKey()),
                nullToEmpty(row.getSecretKey()),
                nullToEmpty(row.getRegion()),
                nullToEmpty(row.getDomain()),
                nullToEmpty(row.getRemark()));
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
