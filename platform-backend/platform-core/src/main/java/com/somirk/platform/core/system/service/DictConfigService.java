package com.somirk.platform.core.system.service;

import com.somirk.platform.shared.api.ApiExceptions;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.system.entity.SysConfig;
import com.somirk.platform.core.system.entity.SysDictData;
import com.somirk.platform.core.system.entity.SysDictType;
import com.somirk.platform.core.system.mapper.SysConfigMapper;
import com.somirk.platform.core.system.mapper.SysDictDataMapper;
import com.somirk.platform.core.system.mapper.SysDictTypeMapper;
import com.somirk.platform.core.system.model.ConfigSaveRequest;
import com.somirk.platform.core.system.model.DictDataSaveRequest;
import com.somirk.platform.core.system.model.DictDataView;
import com.somirk.platform.core.system.model.DictTypeSaveRequest;
import com.somirk.platform.core.system.model.DictTypeView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class DictConfigService {
    private final SysDictTypeMapper dictTypeMapper;
    private final SysDictDataMapper dictDataMapper;
    private final SysConfigMapper configMapper;

    public DictConfigService(
            SysDictTypeMapper dictTypeMapper,
            SysDictDataMapper dictDataMapper,
            SysConfigMapper configMapper) {
        this.dictTypeMapper = dictTypeMapper;
        this.dictDataMapper = dictDataMapper;
        this.configMapper = configMapper;
    }

    public List<DictTypeView> listDictTypes() {
        return dictTypeMapper.selectListByQuery(QueryWrapper.create().orderBy("code", true))
                .stream()
                .map(this::toDictTypeView)
                .toList();
    }

    public UUID createDictType(DictTypeSaveRequest request) {
        if (dictTypeMapper.selectOneByQuery(QueryWrapper.create().where("code = ?", request.code())) != null) {
            throw ApiExceptions.conflict("字典类型编码已存在");
        }
        var row = new SysDictType();
        row.setId(UUID.randomUUID());
        row.setCode(request.code());
        row.setName(request.name());
        row.setStatus(request.status() == null ? "ACTIVE" : request.status());
        row.setRemark(request.remark());
        dictTypeMapper.insert(row);
        return row.getId();
    }

    public void updateDictType(UUID id, DictTypeSaveRequest request) {
        var row = dictTypeMapper.selectOneById(id);
        if (row == null) {
            throw ApiExceptions.notFound("字典类型不存在");
        }
        var existing = dictTypeMapper.selectOneByQuery(
                QueryWrapper.create().where("code = ?", request.code()).and("id <> ?", id));
        if (existing != null) {
            throw ApiExceptions.conflict("字典类型编码已存在");
        }
        var oldCode = row.getCode();
        row.setCode(request.code());
        row.setName(request.name());
        row.setStatus(request.status() == null ? row.getStatus() : request.status());
        row.setRemark(request.remark());
        dictTypeMapper.update(row);
        if (!oldCode.equals(request.code())) {
            var dataRows = dictDataMapper.selectListByQuery(QueryWrapper.create().where("type_code = ?", oldCode));
            for (var data : dataRows) {
                data.setTypeCode(request.code());
                dictDataMapper.update(data);
            }
        }
    }

    @Transactional
    public void deleteDictType(UUID id) {
        var row = dictTypeMapper.selectOneById(id);
        if (row == null) {
            return;
        }
        dictDataMapper.deleteByQuery(QueryWrapper.create().where("type_code = ?", row.getCode()));
        dictTypeMapper.deleteById(id);
    }

    public List<DictDataView> listDictData(String typeCode) {
        return dictDataMapper.selectListByQuery(
                        QueryWrapper.create().where("type_code = ?", typeCode).orderBy("sort", true).orderBy("label", true))
                .stream()
                .map(this::toDictDataView)
                .toList();
    }

    public UUID createDictData(DictDataSaveRequest request) {
        var row = new SysDictData();
        row.setId(UUID.randomUUID());
        row.setTypeCode(request.typeCode());
        row.setLabel(request.label());
        row.setValue(request.value());
        row.setSort(request.sort());
        row.setStatus(request.status() == null ? "ACTIVE" : request.status());
        row.setRemark(request.remark());
        dictDataMapper.insert(row);
        return row.getId();
    }

    public void updateDictData(UUID id, DictDataSaveRequest request) {
        var row = dictDataMapper.selectOneById(id);
        if (row == null) {
            throw ApiExceptions.notFound("字典数据不存在");
        }
        row.setTypeCode(request.typeCode());
        row.setLabel(request.label());
        row.setValue(request.value());
        row.setSort(request.sort());
        row.setStatus(request.status() == null ? row.getStatus() : request.status());
        row.setRemark(request.remark());
        dictDataMapper.update(row);
    }

    public void deleteDictData(UUID id) {
        dictDataMapper.deleteById(id);
    }

    public List<SysConfig> listConfigs() {
        return configMapper.selectListByQuery(QueryWrapper.create().orderBy("config_key", true));
    }

    public String getConfigValue(String key) {
        var row = configMapper.selectOneByQuery(QueryWrapper.create().where("config_key = ?", key));
        return row == null ? null : row.getConfigValue();
    }

    public UUID createConfig(ConfigSaveRequest request) {
        if (configMapper.selectOneByQuery(QueryWrapper.create().where("config_key = ?", request.configKey())) != null) {
            throw ApiExceptions.conflict("参数键已存在");
        }
        var row = new SysConfig();
        row.setId(UUID.randomUUID());
        row.setConfigKey(request.configKey());
        row.setConfigValue(request.configValue());
        row.setName(request.name());
        row.setRemark(request.remark());
        configMapper.insert(row);
        return row.getId();
    }

    public void updateConfig(UUID id, ConfigSaveRequest request) {
        var row = configMapper.selectOneById(id);
        if (row == null) {
            throw ApiExceptions.notFound("参数不存在");
        }
        var existing = configMapper.selectOneByQuery(
                QueryWrapper.create().where("config_key = ?", request.configKey()).and("id <> ?", id));
        if (existing != null) {
            throw ApiExceptions.conflict("参数键已存在");
        }
        row.setConfigKey(request.configKey());
        row.setConfigValue(request.configValue());
        row.setName(request.name());
        row.setRemark(request.remark());
        configMapper.update(row);
    }

    public void deleteConfig(UUID id) {
        configMapper.deleteById(id);
    }

    private DictTypeView toDictTypeView(SysDictType row) {
        return new DictTypeView(
                row.getId().toString(),
                row.getCode(),
                row.getName(),
                row.getStatus(),
                row.getRemark());
    }

    private DictDataView toDictDataView(SysDictData row) {
        return new DictDataView(
                row.getId().toString(),
                row.getTypeCode(),
                row.getLabel(),
                row.getValue(),
                row.getSort(),
                row.getStatus(),
                row.getRemark());
    }
}
