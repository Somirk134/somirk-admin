package com.somirk.platform.core.monitor.job;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.monitor.entity.SysJob;
import com.somirk.platform.core.monitor.mapper.SysJobMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

@Component
public class JobScheduleRegistry implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(JobScheduleRegistry.class);
    private static final TimeZone ZONE = TimeZone.getTimeZone("Asia/Shanghai");

    private final TaskScheduler taskScheduler;
    private final SysJobMapper jobMapper;
    private final JobExecutionRunner executionRunner;
    private final Map<UUID, ScheduledFuture<?>> futures = new ConcurrentHashMap<>();

    public JobScheduleRegistry(
            TaskScheduler taskScheduler,
            SysJobMapper jobMapper,
            JobExecutionRunner executionRunner) {
        this.taskScheduler = taskScheduler;
        this.jobMapper = jobMapper;
        this.executionRunner = executionRunner;
    }

    @Override
    public void run(ApplicationArguments args) {
        jobMapper.selectListByQuery(QueryWrapper.create().where("status = ?", 1))
                .forEach(this::schedule);
        log.debug("已加载启用中的定时任务 {} 个", futures.size());
    }

    public void refresh(SysJob job) {
        if (job == null || job.getId() == null) {
            return;
        }
        cancel(job.getId());
        if (job.getStatus() == 1) {
            schedule(job);
        }
    }

    public void cancel(UUID jobId) {
        ScheduledFuture<?> future = futures.remove(jobId);
        if (future != null) {
            future.cancel(false);
        }
    }

    private void schedule(SysJob job) {
        try {
            CronTrigger trigger = new CronTrigger(job.getCronExpression(), ZONE);
            ScheduledFuture<?> future = taskScheduler.schedule(
                    () -> executionRunner.execute(job.getId(), false),
                    trigger);
            if (future != null) {
                futures.put(job.getId(), future);
            }
        } catch (Exception ex) {
            log.error("定时任务调度失败 id={} cron={} err={}",
                    job.getId(), job.getCronExpression(), ex.getMessage());
        }
    }

    @PreDestroy
    public void shutdown() {
        futures.values().forEach(future -> future.cancel(false));
        futures.clear();
    }
}
