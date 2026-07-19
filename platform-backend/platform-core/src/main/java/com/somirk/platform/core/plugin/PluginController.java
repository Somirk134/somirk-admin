package com.somirk.platform.core.plugin;

import com.somirk.platform.plugin.kernel.lifecycle.PluginLifecycleManager;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/plugins")
@PreAuthorize("@permission.check('platform:plugin:manage')")
public class PluginController {
    private final PluginLifecycleManager lifecycleManager;

    public PluginController(PluginLifecycleManager lifecycleManager) {
        this.lifecycleManager = lifecycleManager;
    }

    @GetMapping
    ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok(lifecycleManager.list(), TraceId.current());
    }

    @PostMapping("/install")
    @PreAuthorize("@permission.check('platform:plugin:install')")
    ApiResponse<Map<String, String>> install(@RequestParam("file") MultipartFile file) throws IOException {
        return ApiResponse.ok(Map.of("pluginId", lifecycleManager.install(file)), TraceId.current());
    }

    @PostMapping("/{pluginId}/start")
    ApiResponse<Map<String, String>> start(@PathVariable String pluginId) {
        lifecycleManager.start(pluginId);
        return ApiResponse.ok(Map.of("status", "RUNNING"), TraceId.current());
    }

    @PostMapping("/{pluginId}/stop")
    ApiResponse<Map<String, String>> stop(@PathVariable String pluginId) {
        lifecycleManager.stop(pluginId);
        return ApiResponse.ok(Map.of("status", "STOPPED"), TraceId.current());
    }

    @DeleteMapping("/{pluginId}")
    ApiResponse<Map<String, String>> uninstall(@PathVariable String pluginId) throws IOException {
        lifecycleManager.uninstall(pluginId);
        return ApiResponse.ok(Map.of("status", "UNINSTALLED"), TraceId.current());
    }

    @GetMapping("/{pluginId}/contributions")
    ApiResponse<List<Map<String, Object>>> contributions(@PathVariable String pluginId) {
        var values = lifecycleManager.contributions(pluginId).stream().map(contribution -> Map.<String, Object>of(
                "menus", contribution.menus(),
                "widgets", contribution.widgets(),
                "data", contribution.data()
        )).toList();
        return ApiResponse.ok(values, TraceId.current());
    }
}
