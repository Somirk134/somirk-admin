package com.somirk.platform.core.system;

import com.somirk.platform.core.system.entity.SysConfig;
import com.somirk.platform.core.system.model.ConfigSaveRequest;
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
@RequestMapping("/api/v1/system/configs")
public class SystemConfigController {
    private final DictConfigService dictConfigService;

    public SystemConfigController(DictConfigService dictConfigService) {
        this.dictConfigService = dictConfigService;
    }

    @GetMapping
    @PreAuthorize("@permission.check('system:config:list')")
    List<SysConfig> configs() {
        return dictConfigService.listConfigs();
    }

    @GetMapping("/value/{key}")
    @PreAuthorize("isAuthenticated()")
    String configValue(@PathVariable String key) {
        return dictConfigService.getConfigValue(key);
    }

    @PostMapping
    @PreAuthorize("@permission.check('system:config:add')")
    UUID createConfig(@Valid @RequestBody ConfigSaveRequest request) {
        return dictConfigService.createConfig(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('system:config:edit')")
    void updateConfig(@PathVariable UUID id, @Valid @RequestBody ConfigSaveRequest request) {
        dictConfigService.updateConfig(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('system:config:delete')")
    void deleteConfig(@PathVariable UUID id) {
        dictConfigService.deleteConfig(id);
    }
}
