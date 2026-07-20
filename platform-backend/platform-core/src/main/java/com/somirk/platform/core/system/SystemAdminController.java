package com.somirk.platform.core.system;

import com.somirk.platform.core.navigation.model.NavigationItem;
import com.somirk.platform.core.system.entity.SysDept;
import com.somirk.platform.core.system.model.ConfigSaveRequest;
import com.somirk.platform.core.system.model.DeptSaveRequest;
import com.somirk.platform.core.system.model.DictDataSaveRequest;
import com.somirk.platform.core.system.model.DictTypeSaveRequest;
import com.somirk.platform.core.system.model.MenuSaveRequest;
import com.somirk.platform.core.system.model.RoleSaveRequest;
import com.somirk.platform.core.system.model.UserSaveRequest;
import com.somirk.platform.core.system.service.DictConfigService;
import com.somirk.platform.core.system.service.SystemAdminService;
import com.somirk.platform.core.system.entity.SysConfig;
import com.somirk.platform.core.system.service.LogRecordService;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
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
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/system")
public class SystemAdminController {
    private final SystemAdminService systemAdminService;
    private final DictConfigService dictConfigService;
    private final LogRecordService logRecordService;

    public SystemAdminController(
            SystemAdminService systemAdminService,
            DictConfigService dictConfigService,
            LogRecordService logRecordService) {
        this.systemAdminService = systemAdminService;
        this.dictConfigService = dictConfigService;
        this.logRecordService = logRecordService;
    }

    @GetMapping("/users")
    @PreAuthorize("@permission.check('system:user:list')")
    ApiResponse<List<Map<String, Object>>> users() {
        return ApiResponse.ok(systemAdminService.listUsers(), TraceId.current());
    }

    @PostMapping("/users")
    @PreAuthorize("@permission.check('system:user:add')")
    ApiResponse<String> createUser(@RequestBody UserSaveRequest request) {
        return ApiResponse.ok(systemAdminService.createUser(request).toString(), TraceId.current());
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("@permission.check('system:user:edit')")
    ApiResponse<Void> updateUser(@PathVariable UUID id, @RequestBody UserSaveRequest request) {
        systemAdminService.updateUser(id, request);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("@permission.check('system:user:delete')")
    ApiResponse<Void> deleteUser(@PathVariable UUID id) {
        systemAdminService.deleteUser(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/users/{id}/approve")
    @PreAuthorize("@permission.check('system:user:edit')")
    ApiResponse<Void> approveUser(@PathVariable UUID id) {
        systemAdminService.approveUser(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/users/{id}/reject")
    @PreAuthorize("@permission.check('system:user:edit')")
    ApiResponse<Void> rejectUser(@PathVariable UUID id) {
        systemAdminService.rejectUser(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/users/{id}/reset-password")
    @PreAuthorize("@permission.check('system:user:edit')")
    ApiResponse<Void> resetUserPassword(@PathVariable UUID id) {
        systemAdminService.resetUserPassword(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/users/{id}/quit")
    @PreAuthorize("@permission.check('system:user:edit')")
    ApiResponse<Void> toggleUserQuit(@PathVariable UUID id) {
        systemAdminService.toggleUserQuit(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/roles")
    @PreAuthorize("@permission.check('system:role:list')")
    ApiResponse<List<Map<String, Object>>> roles() {
        return ApiResponse.ok(systemAdminService.listRoles(), TraceId.current());
    }

    @GetMapping("/permissions")
    @PreAuthorize("@permission.check('system:role:list')")
    ApiResponse<List<String>> permissions() {
        return ApiResponse.ok(systemAdminService.listPermissionOptions(), TraceId.current());
    }

    @PostMapping("/roles")
    @PreAuthorize("@permission.check('system:role:add')")
    ApiResponse<String> createRole(@RequestBody RoleSaveRequest request) {
        return ApiResponse.ok(systemAdminService.createRole(request).toString(), TraceId.current());
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("@permission.check('system:role:edit')")
    ApiResponse<Void> updateRole(@PathVariable UUID id, @RequestBody RoleSaveRequest request) {
        systemAdminService.updateRole(id, request);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/roles/{id}")
    @PreAuthorize("@permission.check('system:role:delete')")
    ApiResponse<Void> deleteRole(@PathVariable UUID id) {
        systemAdminService.deleteRole(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/menus")
    @PreAuthorize("@permission.check('system:menu:list')")
    ApiResponse<List<NavigationItem>> menus() {
        return ApiResponse.ok(systemAdminService.listMenus(), TraceId.current());
    }

    @PostMapping("/menus")
    @PreAuthorize("@permission.any('system:menu:add', 'system:menu:edit')")
    ApiResponse<Void> saveMenu(@RequestBody MenuSaveRequest request) {
        systemAdminService.saveMenu(request);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/menus/{id}")
    @PreAuthorize("@permission.check('system:menu:delete')")
    ApiResponse<Void> deleteMenu(@PathVariable String id) {
        systemAdminService.deleteMenu(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/depts")
    @PreAuthorize("@permission.check('system:dept:list')")
    ApiResponse<List<SysDept>> depts() {
        return ApiResponse.ok(systemAdminService.listDepts(), TraceId.current());
    }

    @PostMapping("/depts")
    @PreAuthorize("@permission.check('system:dept:add')")
    ApiResponse<UUID> createDept(@RequestBody DeptSaveRequest request) {
        return ApiResponse.ok(systemAdminService.createDept(request), TraceId.current());
    }

    @PutMapping("/depts/{id}")
    @PreAuthorize("@permission.check('system:dept:edit')")
    ApiResponse<Void> updateDept(@PathVariable UUID id, @RequestBody DeptSaveRequest request) {
        systemAdminService.updateDept(id, request);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/depts/{id}")
    @PreAuthorize("@permission.check('system:dept:delete')")
    ApiResponse<Void> deleteDept(@PathVariable UUID id) {
        systemAdminService.deleteDept(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/dict/types")
    @PreAuthorize("@permission.check('system:dict:list')")
    ApiResponse<List<Map<String, Object>>> dictTypes() {
        return ApiResponse.ok(dictConfigService.listDictTypes(), TraceId.current());
    }

    @PostMapping("/dict/types")
    @PreAuthorize("@permission.check('system:dict:add')")
    ApiResponse<String> createDictType(@RequestBody DictTypeSaveRequest request) {
        return ApiResponse.ok(dictConfigService.createDictType(request).toString(), TraceId.current());
    }

    @PutMapping("/dict/types/{id}")
    @PreAuthorize("@permission.check('system:dict:edit')")
    ApiResponse<Void> updateDictType(@PathVariable UUID id, @RequestBody DictTypeSaveRequest request) {
        dictConfigService.updateDictType(id, request);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/dict/types/{id}")
    @PreAuthorize("@permission.check('system:dict:delete')")
    ApiResponse<Void> deleteDictType(@PathVariable UUID id) {
        dictConfigService.deleteDictType(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/dict/data/{typeCode}")
    @PreAuthorize("isAuthenticated()")
    ApiResponse<List<Map<String, Object>>> dictData(@PathVariable String typeCode) {
        return ApiResponse.ok(dictConfigService.listDictData(typeCode), TraceId.current());
    }

    @PostMapping("/dict/data")
    @PreAuthorize("@permission.check('system:dict:add')")
    ApiResponse<String> createDictData(@RequestBody DictDataSaveRequest request) {
        return ApiResponse.ok(dictConfigService.createDictData(request).toString(), TraceId.current());
    }

    @PutMapping("/dict/data/{id}")
    @PreAuthorize("@permission.check('system:dict:edit')")
    ApiResponse<Void> updateDictData(@PathVariable UUID id, @RequestBody DictDataSaveRequest request) {
        dictConfigService.updateDictData(id, request);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/dict/data/{id}")
    @PreAuthorize("@permission.check('system:dict:delete')")
    ApiResponse<Void> deleteDictData(@PathVariable UUID id) {
        dictConfigService.deleteDictData(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/configs")
    @PreAuthorize("@permission.check('system:config:list')")
    ApiResponse<List<SysConfig>> configs() {
        return ApiResponse.ok(dictConfigService.listConfigs(), TraceId.current());
    }

    @GetMapping("/configs/value/{key}")
    @PreAuthorize("isAuthenticated()")
    ApiResponse<String> configValue(@PathVariable String key) {
        return ApiResponse.ok(dictConfigService.getConfigValue(key), TraceId.current());
    }

    @PostMapping("/configs")
    @PreAuthorize("@permission.check('system:config:add')")
    ApiResponse<UUID> createConfig(@RequestBody ConfigSaveRequest request) {
        return ApiResponse.ok(dictConfigService.createConfig(request), TraceId.current());
    }

    @PutMapping("/configs/{id}")
    @PreAuthorize("@permission.check('system:config:edit')")
    ApiResponse<Void> updateConfig(@PathVariable UUID id, @RequestBody ConfigSaveRequest request) {
        dictConfigService.updateConfig(id, request);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/configs/{id}")
    @PreAuthorize("@permission.check('system:config:delete')")
    ApiResponse<Void> deleteConfig(@PathVariable UUID id) {
        dictConfigService.deleteConfig(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/oper-logs")
    @PreAuthorize("@permission.check('system:operlog:list')")
    ApiResponse<List<Map<String, Object>>> operLogs() {
        return ApiResponse.ok(logRecordService.listOperLogs(), TraceId.current());
    }

    @GetMapping("/login-logs")
    @PreAuthorize("@permission.check('system:loginlog:list')")
    ApiResponse<List<Map<String, Object>>> loginLogs() {
        return ApiResponse.ok(logRecordService.listLoginLogs(), TraceId.current());
    }
}
