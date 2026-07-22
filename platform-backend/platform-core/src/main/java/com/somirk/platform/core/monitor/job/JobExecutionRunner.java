package com.somirk.platform.core.monitor.job;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.configgroup.ConfigGroupService;
import com.somirk.platform.core.file.config.FileStorageProperties;
import com.somirk.platform.core.monitor.entity.SysJob;
import com.somirk.platform.core.monitor.entity.SysJobLog;
import com.somirk.platform.core.monitor.mapper.SysJobLogMapper;
import com.somirk.platform.core.monitor.mapper.SysJobMapper;
import com.somirk.platform.core.system.mapper.SysLoginLogMapper;
import com.somirk.platform.core.system.mapper.SysOperLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

@Service
public class JobExecutionRunner {
    private static final Logger log = LoggerFactory.getLogger(JobExecutionRunner.class);

    private final SysJobMapper jobMapper;
    private final SysJobLogMapper jobLogMapper;
    private final JobInvokeExecutor invokeExecutor;
    private final ConcurrentHashMap<UUID, AtomicBoolean> runningFlags = new ConcurrentHashMap<>();

    public JobExecutionRunner(
            SysJobMapper jobMapper,
            SysJobLogMapper jobLogMapper,
            JobInvokeExecutor invokeExecutor) {
        this.jobMapper = jobMapper;
        this.jobLogMapper = jobLogMapper;
        this.invokeExecutor = invokeExecutor;
    }

    public void execute(UUID jobId, boolean manual) {
        SysJob job = jobMapper.selectOneById(jobId);
        if (job == null) {
            return;
        }
        if (!manual && job.getStatus() != 1) {
            return;
        }
        AtomicBoolean flag = runningFlags.computeIfAbsent(jobId, id -> new AtomicBoolean(false));
        if (job.getConcurrent() == 0 && !flag.compareAndSet(false, true)) {
            writeLog(job, 1, "任务正在执行中，已跳过本次调度", "concurrent=false");
            return;
        }
        Instant start = Instant.now();
        try {
            Object result = invokeExecutor.invoke(job.getInvokeTarget());
            String message = manual ? "手动执行成功" : "定时执行成功";
            if (result != null) {
                message = message + "：" + result;
            }
            writeLog(job, 0, message, "", start, Instant.now());
        } catch (Exception ex) {
            Throwable root = rootCause(ex);
            log.warn("定时任务执行失败 job={} target={} err={}",
                    job.getJobName(), job.getInvokeTarget(), root.getMessage());
            writeLog(job, 1, manual ? "手动执行失败" : "定时执行失败",
                    stackMessage(root), start, Instant.now());
        } finally {
            if (job.getConcurrent() == 0) {
                flag.set(false);
            }
        }
    }

    private void writeLog(SysJob job, int status, String message, String exceptionInfo) {
        writeLog(job, status, message, exceptionInfo, Instant.now(), Instant.now());
    }

    private void writeLog(
            SysJob job, int status, String message, String exceptionInfo, Instant start, Instant stop) {
        var row = new SysJobLog();
        row.setId(UUID.randomUUID());
        row.setJobName(job.getJobName());
        row.setJobGroup(job.getJobGroup());
        row.setInvokeTarget(job.getInvokeTarget());
        row.setJobMessage(message);
        row.setStatus(status);
        row.setExceptionInfo(exceptionInfo == null ? "" : exceptionInfo);
        row.setStartTime(start);
        row.setStopTime(stop);
        jobLogMapper.insert(row);
    }

    private static Throwable rootCause(Throwable ex) {
        Throwable current = ex;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current;
    }

    private static String stackMessage(Throwable ex) {
        String msg = ex.getMessage();
        if (msg == null || msg.isBlank()) {
            return ex.getClass().getSimpleName();
        }
        return msg.length() > 1000 ? msg.substring(0, 1000) : msg;
    }
}

@Component("siteConfigTask")
class SiteConfigTask {
    private final ConfigGroupService configGroupService;

    SiteConfigTask(ConfigGroupService configGroupService) {
        this.configGroupService = configGroupService;
    }

    public String refresh() {
        configGroupService.refresh();
        return "站点配置缓存已刷新";
    }
}

@Component("cleanupTask")
class CleanupTask {
    private final FileStorageProperties fileStorageProperties;

    CleanupTask(FileStorageProperties fileStorageProperties) {
        this.fileStorageProperties = fileStorageProperties;
    }

    public String run() throws IOException {
        Path dir = Path.of(fileStorageProperties.getUploadDir(), "tmp");
        if (!Files.isDirectory(dir)) {
            Files.createDirectories(dir);
            return "临时目录为空";
        }
        Instant cutoff = Instant.now().minus(7, ChronoUnit.DAYS);
        int deleted = 0;
        try (Stream<Path> stream = Files.walk(dir)) {
            for (Path path : stream.filter(Files::isRegularFile).toList()) {
                Instant modified = Files.getLastModifiedTime(path).toInstant();
                if (modified.isBefore(cutoff)) {
                    Files.deleteIfExists(path);
                    deleted++;
                }
            }
        }
        return "已清理 " + deleted + " 个临时文件";
    }
}

@Component("logCleanupTask")
class LogCleanupTask {
    private final SysOperLogMapper operLogMapper;
    private final SysLoginLogMapper loginLogMapper;

    LogCleanupTask(SysOperLogMapper operLogMapper, SysLoginLogMapper loginLogMapper) {
        this.operLogMapper = operLogMapper;
        this.loginLogMapper = loginLogMapper;
    }

    public String cleanOperLog() {
        Instant cutoff = Instant.now().minus(30, ChronoUnit.DAYS);
        int before = Math.toIntExact(operLogMapper.selectCountByQuery(QueryWrapper.create()));
        operLogMapper.deleteByQuery(QueryWrapper.create().where("created_at < ?", cutoff));
        int after = Math.toIntExact(operLogMapper.selectCountByQuery(QueryWrapper.create()));
        return "清理操作日志 " + Math.max(0, before - after) + " 条";
    }

    public String cleanLoginLog() {
        Instant cutoff = Instant.now().minus(30, ChronoUnit.DAYS);
        int before = Math.toIntExact(loginLogMapper.selectCountByQuery(QueryWrapper.create()));
        loginLogMapper.deleteByQuery(QueryWrapper.create().where("created_at < ?", cutoff));
        int after = Math.toIntExact(loginLogMapper.selectCountByQuery(QueryWrapper.create()));
        return "清理登录日志 " + Math.max(0, before - after) + " 条";
    }
}
