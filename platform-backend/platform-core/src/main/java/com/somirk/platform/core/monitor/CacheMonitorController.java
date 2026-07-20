package com.somirk.platform.core.monitor;

import com.somirk.platform.core.monitor.model.CacheStatsView;
import com.somirk.platform.core.monitor.model.CacheValueDetailView;
import com.somirk.platform.core.monitor.service.CacheMonitorService;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/monitor/cache")
public class CacheMonitorController {
    private final CacheMonitorService cacheMonitorService;

    public CacheMonitorController(CacheMonitorService cacheMonitorService) {
        this.cacheMonitorService = cacheMonitorService;
    }

    @GetMapping("/stats")
    @PreAuthorize("@permission.check('monitor:cache:view')")
    ApiResponse<CacheStatsView> stats() {
        return ApiResponse.ok(cacheMonitorService.stats(), TraceId.current());
    }

    @GetMapping("/keys")
    @PreAuthorize("@permission.check('monitor:cache:view')")
    ApiResponse<List<String>> keys(@RequestParam(required = false) String pattern) {
        return ApiResponse.ok(cacheMonitorService.keys(pattern), TraceId.current());
    }

    @GetMapping("/value")
    @PreAuthorize("@permission.check('monitor:cache:view')")
    ApiResponse<CacheValueDetailView> value(@RequestParam String key) {
        return ApiResponse.ok(cacheMonitorService.value(key), TraceId.current());
    }

    @DeleteMapping
    @PreAuthorize("@permission.check('monitor:cache:view')")
    ApiResponse<Void> delete(@RequestParam String key) {
        cacheMonitorService.delete(key);
        return ApiResponse.ok(null, TraceId.current());
    }
}
