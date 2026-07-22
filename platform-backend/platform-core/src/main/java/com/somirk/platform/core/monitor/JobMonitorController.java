package com.somirk.platform.core.monitor;

import com.somirk.platform.core.monitor.model.JobLogStatisticsView;
import com.somirk.platform.core.monitor.model.JobSaveRequest;
import com.somirk.platform.core.monitor.model.JobStatusRequest;
import com.somirk.platform.shared.api.PageResult;
import com.somirk.platform.core.monitor.model.SysJobLogView;
import com.somirk.platform.core.monitor.model.SysJobView;
import com.somirk.platform.core.monitor.service.JobMonitorService;
import jakarta.validation.Valid;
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
    PageResult<SysJobView> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String jobName,
            @RequestParam(required = false) String jobGroup,
            @RequestParam(required = false) Integer status) {
        return jobMonitorService.pageJobs(page, pageSize, jobName, jobGroup, status);
    }

    @PostMapping
    @PreAuthorize("@permission.check('monitor:job:add')")
    void create(@Valid @RequestBody JobSaveRequest body) {
        jobMonitorService.createJob(body);
        
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('monitor:job:edit')")
    void update(@PathVariable String id, @Valid @RequestBody JobSaveRequest body) {
        jobMonitorService.updateJob(id, body);
        
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('monitor:job:delete')")
    void delete(@PathVariable String id) {
        jobMonitorService.deleteJob(id);
        
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("@permission.check('monitor:job:edit')")
    void changeStatus(@PathVariable String id, @RequestBody JobStatusRequest body) {
        jobMonitorService.changeStatus(id, body == null ? null : body.status());
        
    }

    @PostMapping("/{id}/run")
    @PreAuthorize("@permission.check('monitor:job:run')")
    void run(@PathVariable String id) {
        jobMonitorService.runJob(id);
        
    }

    @GetMapping("/logs/page")
    @PreAuthorize("@permission.check('monitor:job:list')")
    PageResult<SysJobLogView> logPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String jobName,
            @RequestParam(required = false) String jobGroup,
            @RequestParam(required = false) Integer status) {
        return jobMonitorService.pageJobLogs(page, pageSize, jobName, jobGroup, status);
    }

    @GetMapping("/logs/statistics")
    @PreAuthorize("@permission.check('monitor:job:list')")
    JobLogStatisticsView logStatistics() {
        return jobMonitorService.jobLogStatistics();
    }
}
