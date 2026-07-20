package com.somirk.platform.core.monitor;

import com.somirk.platform.core.monitor.model.LoginLogItemView;
import com.somirk.platform.core.monitor.model.MonitorPageResult;
import com.somirk.platform.core.monitor.model.OnlineUserView;
import com.somirk.platform.core.monitor.model.OperLogItemView;
import com.somirk.platform.core.monitor.service.MonitorService;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/monitor")
public class MonitorController {
    private final MonitorService monitorService;

    public MonitorController(MonitorService monitorService) {
        this.monitorService = monitorService;
    }

    @GetMapping("/oper-logs")
    @PreAuthorize("@permission.check('system:operlog:list')")
    ApiResponse<MonitorPageResult<OperLogItemView>> operLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String operName,
            @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(monitorService.pageOperLogs(page, pageSize, title, operName, status), TraceId.current());
    }

    @DeleteMapping("/oper-logs")
    @PreAuthorize("@permission.check('system:operlog:delete')")
    ApiResponse<Void> cleanOperLogs() {
        monitorService.cleanOperLogs();
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/oper-logs/{id}")
    @PreAuthorize("@permission.check('system:operlog:delete')")
    ApiResponse<Void> deleteOperLog(@PathVariable String id) {
        monitorService.deleteOperLog(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/login-logs")
    @PreAuthorize("@permission.check('system:loginlog:list')")
    ApiResponse<MonitorPageResult<LoginLogItemView>> loginLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(monitorService.pageLoginLogs(page, pageSize, username, status), TraceId.current());
    }

    @DeleteMapping("/login-logs")
    @PreAuthorize("@permission.check('system:loginlog:delete')")
    ApiResponse<Void> cleanLoginLogs() {
        monitorService.cleanLoginLogs();
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/login-logs/{id}")
    @PreAuthorize("@permission.check('system:loginlog:delete')")
    ApiResponse<Void> deleteLoginLog(@PathVariable String id) {
        monitorService.deleteLoginLog(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/online")
    @PreAuthorize("@permission.check('monitor:online:list')")
    ApiResponse<List<OnlineUserView>> onlineList() {
        return ApiResponse.ok(monitorService.listOnlineUsers(), TraceId.current());
    }

    @DeleteMapping("/online/{tokenId}")
    @PreAuthorize("@permission.check('monitor:online:kick')")
    ApiResponse<Void> kickOnline(@PathVariable String tokenId) {
        monitorService.kickOnline(tokenId);
        return ApiResponse.ok(null, TraceId.current());
    }
}
