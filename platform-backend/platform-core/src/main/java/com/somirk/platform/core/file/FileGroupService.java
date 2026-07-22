package com.somirk.platform.core.file;

import com.somirk.platform.shared.api.ApiExceptions;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.file.entity.SysFile;
import com.somirk.platform.core.file.entity.SysFileGroup;
import com.somirk.platform.core.file.mapper.SysFileGroupMapper;
import com.somirk.platform.core.file.mapper.SysFileMapper;
import com.somirk.platform.core.file.model.FileGroupItemView;
import com.somirk.platform.core.file.model.FileGroupListResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class FileGroupService {
    private final SysFileGroupMapper fileGroupMapper;
    private final SysFileMapper fileMapper;

    public FileGroupService(SysFileGroupMapper fileGroupMapper, SysFileMapper fileMapper) {
        this.fileGroupMapper = fileGroupMapper;
        this.fileMapper = fileMapper;
    }

    public FileGroupListResult list() {
        var files = fileMapper.selectAll();
        long ungrouped = files.stream()
                .filter(file -> file.getGroupId() == null || file.getGroupId().isBlank())
                .count();
        var groups = fileGroupMapper.selectListByQuery(QueryWrapper.create().orderBy("created_at", true)).stream()
                .map(group -> new FileGroupItemView(
                        group.getId(),
                        group.getName(),
                        files.stream().filter(file -> group.getId().equals(file.getGroupId())).count()))
                .toList();
        return new FileGroupListResult(groups, ungrouped);
    }

    public String create(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            throw ApiExceptions.conflict("分组名称不能为空");
        }
        if (fileGroupMapper.selectOneByQuery(QueryWrapper.create().where("name = ?", trimmed)) != null) {
            throw ApiExceptions.conflict("分组名称已存在");
        }
        var row = new SysFileGroup();
        row.setId("fg-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        row.setName(trimmed);
        fileGroupMapper.insert(row);
        return row.getId();
    }

    public void update(String id, String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            throw ApiExceptions.conflict("分组名称不能为空");
        }
        var row = fileGroupMapper.selectOneById(id);
        if (row == null) {
            throw ApiExceptions.notFound("分组不存在");
        }
        row.setName(trimmed);
        fileGroupMapper.update(row);
    }

    @Transactional
    public void remove(String id) {
        fileGroupMapper.deleteById(id);
        var files = fileMapper.selectListByQuery(QueryWrapper.create().where("group_id = ?", id));
        for (SysFile file : files) {
            file.setGroupId(null);
            fileMapper.update(file);
        }
    }
}
