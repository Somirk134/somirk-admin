package com.somirk.platform.core.file.storage;

import com.somirk.platform.shared.api.ApiExceptions;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import com.somirk.platform.core.file.config.FileStorageProperties;
import com.somirk.platform.core.file.entity.SysFileConfig;
import com.somirk.platform.core.file.mapper.SysFileConfigMapper;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ObjectStorageFactory {
    private final SysFileConfigMapper fileConfigMapper;
    private final FileStorageProperties properties;
    private final ConfigJsonReader configJsonReader;

    public ObjectStorageFactory(
            SysFileConfigMapper fileConfigMapper,
            FileStorageProperties properties,
            ConfigJsonReader configJsonReader) {
        this.fileConfigMapper = fileConfigMapper;
        this.properties = properties;
        this.configJsonReader = configJsonReader;
    }

    /** 主存储：优先使用系统配置「文件配置」(storage)，不再依赖 sys_file_config 主配置 */
    public ObjectStorage master() {
        return from(settings().toFileConfig());
    }

    public StorageSettings settings() {
        return StorageSettings.from(configJsonReader, properties);
    }

    public ObjectStorage fromId(UUID id) {
        var row = fileConfigMapper.selectOneById(id);
        if (row == null) {
            throw ApiExceptions.notFound("文件存储配置不存在");
        }
        return from(row);
    }

    public ObjectStorage from(SysFileConfig config) {
        String type = config.getStorageType() == null ? "local" : config.getStorageType().trim().toLowerCase();
        return switch (type) {
            case "minio" -> new MinioObjectStorage(config);
            case "rustfs" -> new S3CompatibleObjectStorage(config);
            case "aliyun", "tencent", "s3", "oss", "cos" -> new S3CompatibleObjectStorage(config);
            default -> new LocalObjectStorage(config, properties);
        };
    }

    /** 兼容旧接口：仍可查询 sys_file_config 主配置记录（测试连接等） */
    public SysFileConfig findLegacyMasterRow() {
        return fileConfigMapper.selectOneByQuery(QueryWrapper.create().where("is_master = ?", true));
    }
}
