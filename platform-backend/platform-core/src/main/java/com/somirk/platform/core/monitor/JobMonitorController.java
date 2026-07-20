package com.somirk.platform.core.monitor;

import com.somirk.platform.core.monitor.model.JobLogStatisticsView;
import com.somirk.platform.core.monitor.model.JobSaveRequest;
import com.somirk.platform.core.monitor.model.JobStatusRequest;
import com.somirk.platform.core.monitor.model.MonitorPageResult;
import com.somirk.platform.core.monitor.model.SysJobLogView;
import com.somirk.platform.core.monitor.model.SysJobView;
import com.somirk.platform.core.monitor.service.JobMonitorService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/monitor/jobs")
public class JobMonitorController {
    private final JobMonitorService jobMonitorService;

    public JobMonitorController(JobMonitorService jobMonitorService) {
        this.jobMonitorService = jobMonitorService;
    }

    @GetMapping("/page")
    @PreAuthorize("@permission.check('monitor:job:list')")
    ApiResponse<MonitorPageResult<SysJobView>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String jobName,
            @RequestParam(required = false) String jobGroup,
            @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(jobMonitorService.pageJobs(page, pageSize, jobName, jobGroup, status), TraceId.current());
    }

    @PostMapping
    @PreAuthorize("@permission.check('monitor:job:add')")
    ApiResponse<Void> create(@RequestBody JobSaveRequest body) {
        jobMonitorService.createJob(body);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('monitor:job:edit')")
    ApiResponse<Void> update(@PathVariable String id, @RequestBody JobSaveRequest body) {
        jobMonitorService.updateJob(id, body);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('monitor:job:delete')")
    ApiResponse<Void> delete(@PathVariable String id) {
        jobMonitorService.deleteJob(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("@permission.check('monitor:job:edit')")
    ApiResponse<Void> changeStatus(@PathVariable String id, @RequestBody JobStatusRequest body) {
        jobMonitorService.changeStatus(id, body == null ? null : body.status());
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/{id}/run")
    @PreAuthorize("@permission.check('monitor:job:run')")
    ApiResponse<Void> run(@PathVariable String id) {
        jobMonitorService.runJob(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/logs/page")
    @PreAuthorize("@permission.check('monitor:job:list')")
    ApiResponse<MonitorPageResult<SysJobLogView>> logPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String jobName,
            @RequestParam(required = false) String jobGroup,
            @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(jobMonitorService.pageJobLogs(page, pageSize, jobName, jobGroup, status), TraceId.current());
    }

    @GetMapping("/logs/statistics")
    @PreAuthorize("@permission.check('monitor:job:list')")
    ApiResponse<JobLogStatisticsView> logStatistics() {
        return ApiResponse.ok(jobMonitorService.jobLogStatistics(), TraceId.current());
    }
}
