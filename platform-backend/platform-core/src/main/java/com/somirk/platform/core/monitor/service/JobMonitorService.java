package com.somirk.platform.core.monitor.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.monitor.entity.SysJob;
import com.somirk.platform.core.monitor.entity.SysJobLog;
import com.somirk.platform.core.monitor.job.JobExecutionRunner;
import com.somirk.platform.core.monitor.job.JobScheduleRegistry;
import com.somirk.platform.core.monitor.mapper.SysJobLogMapper;
import com.somirk.platform.core.monitor.mapper.SysJobMapper;
import com.somirk.platform.core.monitor.model.JobLogDailyStatView;
import com.somirk.platform.core.monitor.model.JobLogStatisticsView;
import com.somirk.platform.core.monitor.model.JobSaveRequest;
import com.somirk.platform.core.monitor.model.MonitorPageResult;
import com.somirk.platform.core.monitor.model.SysJobLogView;
import com.somirk.platform.core.monitor.model.SysJobView;
import com.somirk.platform.core.monitor.support.MonitorSupport;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.UUID;

@Service
public class JobMonitorService {
    private final SysJobMapper jobMapper;
    private final SysJobLogMapper jobLogMapper;
    private final JobScheduleRegistry jobScheduleRegistry;
    private final JobExecutionRunner jobExecutionRunner;

    public JobMonitorService(
            SysJobMapper jobMapper,
            SysJobLogMapper jobLogMapper,
            JobScheduleRegistry jobScheduleRegistry,
            JobExecutionRunner jobExecutionRunner) {
        this.jobMapper = jobMapper;
        this.jobLogMapper = jobLogMapper;
        this.jobScheduleRegistry = jobScheduleRegistry;
        this.jobExecutionRunner = jobExecutionRunner;
    }

    public MonitorPageResult<SysJobView> pageJobs(
            int page, int pageSize, String jobName, String jobGroup, Integer status) {
        var query = QueryWrapper.create().orderBy("created_at", false);
        if (jobName != null && !jobName.isBlank()) {
            query.and("job_name like ?", "%" + jobName.trim() + "%");
        }
        if (jobGroup != null && !jobGroup.isBlank()) {
            query.and("job_group like ?", "%" + jobGroup.trim() + "%");
        }
        if (status != null) {
            query.and("status = ?", status);
        }
        var result = jobMapper.paginate(Page.of(page, pageSize), query);
        return new MonitorPageResult<>(
                result.getRecords().stream().map(this::toJobView).toList(),
                result.getTotalRow());
    }

    @Transactional
    public void createJob(JobSaveRequest body) {
        var row = new SysJob();
        row.setId(UUID.randomUUID());
        applyJobFields(row, body);
        row.setCreatedAt(Instant.now());
        jobMapper.insert(row);
        jobScheduleRegistry.refresh(row);
    }

    @Transactional
    public void updateJob(String id, JobSaveRequest body) {
        var row = requireJob(id);
        applyJobFields(row, body);
        jobMapper.update(row);
        jobScheduleRegistry.refresh(row);
    }

    @Transactional
    public void deleteJob(String id) {
        UUID uuid = UUID.fromString(id);
        jobScheduleRegistry.cancel(uuid);
        jobMapper.deleteById(uuid);
    }

    @Transactional
    public void changeStatus(String id, Integer status) {
        if (status == null) {
            throw new IllegalArgumentException("status 不能为空");
        }
        var row = requireJob(id);
        row.setStatus(status);
        jobMapper.update(row);
        jobScheduleRegistry.refresh(row);
    }

    public void runJob(String id) {
        jobExecutionRunner.execute(UUID.fromString(id), true);
    }

    public MonitorPageResult<SysJobLogView> pageJobLogs(
            int page, int pageSize, String jobName, String jobGroup, Integer status) {
        var query = QueryWrapper.create().orderBy("start_time", false);
        if (jobName != null && !jobName.isBlank()) {
            query.and("job_name like ?", "%" + jobName.trim() + "%");
        }
        if (jobGroup != null && !jobGroup.isBlank()) {
            query.and("job_group like ?", "%" + jobGroup.trim() + "%");
        }
        if (status != null) {
            query.and("status = ?", status);
        }
        var result = jobLogMapper.paginate(Page.of(page, pageSize), query);
        return new MonitorPageResult<>(
                result.getRecords().stream().map(this::toJobLogView).toList(),
                result.getTotalRow());
    }

    public JobLogStatisticsView jobLogStatistics() {
        var logs = jobLogMapper.selectAll();
        long successCount = logs.stream().filter(item -> item.getStatus() == 0).count();
        long failCount = logs.stream().filter(item -> item.getStatus() != 0).count();
        var dailyMap = new HashMap<String, long[]>();
        for (var item : logs) {
            var execDate = MonitorSupport.formatMonitorDateTime(item.getStartTime());
            if (execDate.length() >= 10) {
                execDate = execDate.substring(0, 10);
            }
            var bucket = dailyMap.computeIfAbsent(execDate, key -> new long[2]);
            if (item.getStatus() == 0) {
                bucket[0] += 1;
            } else {
                bucket[1] += 1;
            }
        }
        var dailyStats = dailyMap.entrySet().stream()
                .sorted(Comparator.comparing(java.util.Map.Entry::getKey))
                .map(entry -> new JobLogDailyStatView(entry.getKey(), entry.getValue()[0], entry.getValue()[1]))
                .toList();
        return new JobLogStatisticsView(logs.size(), successCount, failCount, dailyStats);
    }

    private SysJob requireJob(String id) {
        var row = jobMapper.selectOneById(UUID.fromString(id));
        if (row == null) {
            throw new IllegalArgumentException("定时任务不存在");
        }
        return row;
    }

    private void applyJobFields(SysJob row, JobSaveRequest body) {
        if (body.jobName() == null || body.jobName().isBlank()) {
            throw new IllegalArgumentException("任务名称不能为空");
        }
        if (body.invokeTarget() == null || body.invokeTarget().isBlank()) {
            throw new IllegalArgumentException("调用目标不能为空");
        }
        if (body.cronExpression() == null || body.cronExpression().isBlank()) {
            throw new IllegalArgumentException("cron 表达式不能为空");
        }
        if (!CronExpression.isValidExpression(body.cronExpression().trim())) {
            throw new IllegalArgumentException("cron 表达式无效");
        }
        row.setJobName(body.jobName().trim());
        row.setJobGroup(body.jobGroup() == null || body.jobGroup().isBlank() ? "DEFAULT" : body.jobGroup().trim());
        row.setInvokeTarget(body.invokeTarget().trim());
        row.setCronExpression(body.cronExpression().trim());
        row.setMisfirePolicy(body.misfirePolicy() == null ? 3 : body.misfirePolicy());
        row.setConcurrent(body.concurrent() == null ? 1 : body.concurrent());
        row.setStatus(body.status() == null ? 0 : body.status());
        row.setRemark(body.remark());
    }

    private SysJobView toJobView(SysJob row) {
        return new SysJobView(
                row.getId() == null ? "" : row.getId().toString(),
                row.getJobName() == null ? "" : row.getJobName(),
                row.getJobGroup() == null ? "" : row.getJobGroup(),
                row.getInvokeTarget() == null ? "" : row.getInvokeTarget(),
                row.getCronExpression() == null ? "" : row.getCronExpression(),
                row.getMisfirePolicy(),
                row.getConcurrent(),
                row.getStatus(),
                row.getRemark(),
                MonitorSupport.formatMonitorDateTime(row.getCreatedAt()));
    }

    private SysJobLogView toJobLogView(SysJobLog row) {
        return new SysJobLogView(
                row.getId() == null ? "" : row.getId().toString(),
                row.getJobName() == null ? "" : row.getJobName(),
                row.getJobGroup() == null ? "" : row.getJobGroup(),
                row.getInvokeTarget() == null ? "" : row.getInvokeTarget(),
                row.getJobMessage() == null ? "" : row.getJobMessage(),
                row.getStatus(),
                row.getExceptionInfo() == null ? "" : row.getExceptionInfo(),
                MonitorSupport.formatMonitorDateTime(row.getStartTime()),
                MonitorSupport.formatMonitorDateTime(row.getStopTime()));
    }
}
