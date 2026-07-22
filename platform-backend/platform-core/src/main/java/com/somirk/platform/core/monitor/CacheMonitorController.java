package com.somirk.platform.core.monitor;

import com.somirk.platform.core.monitor.model.CacheStatsView;
import com.somirk.platform.core.monitor.model.CacheValueDetailView;
import com.somirk.platform.core.monitor.service.CacheMonitorService;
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
    CacheStatsView stats() {
        return cacheMonitorService.stats();
    }

    @GetMapping("/keys")
    @PreAuthorize("@permission.check('monitor:cache:view')")
    List<String> keys(@RequestParam(required = false) String pattern) {
        return cacheMonitorService.keys(pattern);
    }

    @GetMapping("/value")
    @PreAuthorize("@permission.check('monitor:cache:view')")
    CacheValueDetailView value(@RequestParam String key) {
        return cacheMonitorService.value(key);
    }

    @DeleteMapping
    @PreAuthorize("@permission.check('monitor:cache:view')")
    void delete(@RequestParam String key) {
        cacheMonitorService.delete(key);
        
    }
}
