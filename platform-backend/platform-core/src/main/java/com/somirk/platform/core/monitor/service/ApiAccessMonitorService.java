package com.somirk.platform.core.monitor.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.monitor.entity.SysApiAccessLog;
import com.somirk.platform.core.monitor.mapper.SysApiAccessLogMapper;
import com.somirk.platform.core.monitor.model.ApiAccessDailyBucketView;
import com.somirk.platform.core.monitor.model.ApiAccessLogView;
import com.somirk.platform.core.monitor.model.ApiAccessStatisticsView;
import com.somirk.platform.core.monitor.model.ApiAccessTopPathView;
import com.somirk.platform.core.monitor.model.MonitorPageResult;
import com.somirk.platform.core.monitor.support.MonitorSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.UUID;

@Service
public class ApiAccessMonitorService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysApiAccessLogMapper apiAccessLogMapper;

    public ApiAccessMonitorService(SysApiAccessLogMapper apiAccessLogMapper) {
        this.apiAccessLogMapper = apiAccessLogMapper;
    }

    public MonitorPageResult<ApiAccessLogView> page(
            int page,
            int pageSize,
            String apiPath,
            String method,
            Integer success,
            String startTime,
            String endTime) {
        var query = QueryWrapper.create().orderBy("start_time", false);
        if (apiPath != null && !apiPath.isBlank()) {
            query.and("api_path like ?", "%" + apiPath.trim() + "%");
        }
        if (method != null && !method.isBlank()) {
            query.and("method = ?", method.trim().toUpperCase());
        }
        if (success != null) {
            query.and("success = ?", success);
        }
        var start = parseDateTime(startTime);
        if (start != null) {
            query.and("start_time >= ?", start);
        }
        var end = parseDateTime(endTime);
        if (end != null) {
            query.and("start_time <= ?", end);
        }
        var result = apiAccessLogMapper.paginate(Page.of(page, pageSize), query);
        return new MonitorPageResult<>(
                result.getRecords().stream().map(this::toView).toList(),
                result.getTotalRow());
    }

    public ApiAccessStatisticsView statistics(String startDate, String endDate) {
        var query = QueryWrapper.create().orderBy("start_time", true);
        var start = parseDateStart(startDate);
        if (start != null) {
            query.and("start_time >= ?", start);
        }
        var end = parseDateEnd(endDate);
        if (end != null) {
            query.and("start_time <= ?", end);
        }
        var records = apiAccessLogMapper.selectListByQuery(query);
        var dailyStats = new LinkedHashMap<String, ApiAccessDailyBucketView>();
        var methodCount = new HashMap<String, Long>();
        var pathCount = new HashMap<String, Long>();
        long successCount = 0;
        long failCount = 0;

        for (var record : records) {
            var day = MonitorSupport.formatMonitorDateTime(record.getStartTime());
            if (day.length() >= 10) {
                day = day.substring(0, 10);
            }
            var bucket = dailyStats.getOrDefault(day, new ApiAccessDailyBucketView(0, 0, 0));
            long total = bucket.total() + 1;
            long success = bucket.success();
            long fail = bucket.fail();
            if (record.getSuccess() == 1) {
                successCount += 1;
                success += 1;
            } else {
                failCount += 1;
                fail += 1;
            }
            dailyStats.put(day, new ApiAccessDailyBucketView(total, success, fail));
            var method = record.getMethod() == null ? "" : record.getMethod();
            methodCount.merge(method, 1L, Long::sum);
            var path = record.getApiPath() == null ? "" : record.getApiPath();
            pathCount.merge(path, 1L, Long::sum);
        }

        var topPaths = pathCount.entrySet().stream()
                .map(entry -> new ApiAccessTopPathView(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingLong(ApiAccessTopPathView::count).reversed())
                .limit(10)
                .toList();

        return new ApiAccessStatisticsView(
                records.size(),
                successCount,
                failCount,
                dailyStats,
                topPaths,
                methodCount);
    }

    @Transactional
    public void record(
            String apiPath,
            String method,
            int statusCode,
            int success,
            int costTime,
            String ip,
            Long userId,
            Instant startTime,
            Instant endTime) {
        var row = new SysApiAccessLog();
        row.setId(UUID.randomUUID());
        row.setApiPath(apiPath);
        row.setMethod(method);
        row.setStatusCode(statusCode);
        row.setSuccess(success);
        row.setCostTime(costTime);
        row.setIp(ip);
        row.setUserId(userId);
        row.setStartTime(startTime);
        row.setEndTime(endTime);
        apiAccessLogMapper.insert(row);
    }

    private ApiAccessLogView toView(SysApiAccessLog row) {
        return new ApiAccessLogView(
                row.getId() == null ? "" : row.getId().toString(),
                MonitorSupport.formatMonitorDateTime(row.getStartTime()),
                row.getEndTime() == null ? null : MonitorSupport.formatMonitorDateTime(row.getEndTime()),
                row.getApiPath(),
                row.getMethod(),
                row.getStatusCode(),
                row.getSuccess(),
                row.getCostTime(),
                row.getIp(),
                row.getUserId());
    }

    private Instant parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        var text = value.trim().replace('T', ' ');
        if (text.length() == 10) {
            text = text + " 00:00:00";
        }
        try {
            return LocalDateTime.parse(text, DATE_TIME).atZone(ZONE).toInstant();
        } catch (Exception ignored) {
            return null;
        }
    }

    private Instant parseDateStart(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim()).atStartOfDay(ZONE).toInstant();
        } catch (Exception ignored) {
            return null;
        }
    }

    private Instant parseDateEnd(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim()).plusDays(1).atStartOfDay(ZONE).toInstant().minusMillis(1);
        } catch (Exception ignored) {
            return null;
        }
    }
}
