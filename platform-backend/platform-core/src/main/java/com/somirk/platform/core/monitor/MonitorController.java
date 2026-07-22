package com.somirk.platform.core.monitor;

import com.somirk.platform.core.monitor.model.LoginLogItemView;
import com.somirk.platform.shared.api.PageResult;
import com.somirk.platform.core.monitor.model.OnlineUserView;
import com.somirk.platform.core.monitor.model.OperLogItemView;
import com.somirk.platform.core.monitor.service.MonitorService;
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
    PageResult<OperLogItemView> operLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String operName,
            @RequestParam(required = false) Integer status) {
        return monitorService.pageOperLogs(page, pageSize, title, operName, status);
    }

    @DeleteMapping("/oper-logs")
    @PreAuthorize("@permission.check('system:operlog:delete')")
    void cleanOperLogs() {
        monitorService.cleanOperLogs();
        
    }

    @DeleteMapping("/oper-logs/{id}")
    @PreAuthorize("@permission.check('system:operlog:delete')")
    void deleteOperLog(@PathVariable String id) {
        monitorService.deleteOperLog(id);
        
    }

    @GetMapping("/login-logs")
    @PreAuthorize("@permission.check('system:loginlog:list')")
    PageResult<LoginLogItemView> loginLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer status) {
        return monitorService.pageLoginLogs(page, pageSize, username, status);
    }

    @DeleteMapping("/login-logs")
    @PreAuthorize("@permission.check('system:loginlog:delete')")
    void cleanLoginLogs() {
        monitorService.cleanLoginLogs();
        
    }

    @DeleteMapping("/login-logs/{id}")
    @PreAuthorize("@permission.check('system:loginlog:delete')")
    void deleteLoginLog(@PathVariable String id) {
        monitorService.deleteLoginLog(id);
        
    }

    @GetMapping("/online")
    @PreAuthorize("@permission.check('monitor:online:list')")
    List<OnlineUserView> onlineList() {
        return monitorService.listOnlineUsers();
    }

    @DeleteMapping("/online/{tokenId}")
    @PreAuthorize("@permission.check('monitor:online:kick')")
    void kickOnline(@PathVariable String tokenId) {
        monitorService.kickOnline(tokenId);
        
    }
}
