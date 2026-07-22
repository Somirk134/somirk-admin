package com.somirk.platform.core.system;

import com.somirk.platform.core.system.model.DictDataSaveRequest;
import com.somirk.platform.core.system.model.DictDataView;
import com.somirk.platform.core.system.model.DictTypeSaveRequest;
import com.somirk.platform.core.system.model.DictTypeView;
import com.somirk.platform.core.system.service.DictConfigService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/system/dict")
public class SystemDictController {
    private final DictConfigService dictConfigService;

    public SystemDictController(DictConfigService dictConfigService) {
        this.dictConfigService = dictConfigService;
    }

    @GetMapping("/types")
    @PreAuthorize("@permission.check('system:dict:list')")
    List<DictTypeView> dictTypes() {
        return dictConfigService.listDictTypes();
    }

    @PostMapping("/types")
    @PreAuthorize("@permission.check('system:dict:add')")
    String createDictType(@Valid @RequestBody DictTypeSaveRequest request) {
        return dictConfigService.createDictType(request).toString();
    }

    @PutMapping("/types/{id}")
    @PreAuthorize("@permission.check('system:dict:edit')")
    void updateDictType(@PathVariable UUID id, @Valid @RequestBody DictTypeSaveRequest request) {
        dictConfigService.updateDictType(id, request);
    }

    @DeleteMapping("/types/{id}")
    @PreAuthorize("@permission.check('system:dict:delete')")
    void deleteDictType(@PathVariable UUID id) {
        dictConfigService.deleteDictType(id);
    }

    @GetMapping("/data/{typeCode}")
    @PreAuthorize("isAuthenticated()")
    List<DictDataView> dictData(@PathVariable String typeCode) {
        return dictConfigService.listDictData(typeCode);
    }

    @PostMapping("/data")
    @PreAuthorize("@permission.check('system:dict:add')")
    String createDictData(@Valid @RequestBody DictDataSaveRequest request) {
        return dictConfigService.createDictData(request).toString();
    }

    @PutMapping("/data/{id}")
    @PreAuthorize("@permission.check('system:dict:edit')")
    void updateDictData(@PathVariable UUID id, @Valid @RequestBody DictDataSaveRequest request) {
        dictConfigService.updateDictData(id, request);
    }

    @DeleteMapping("/data/{id}")
    @PreAuthorize("@permission.check('system:dict:delete')")
    void deleteDictData(@PathVariable UUID id) {
        dictConfigService.deleteDictData(id);
    }
}
