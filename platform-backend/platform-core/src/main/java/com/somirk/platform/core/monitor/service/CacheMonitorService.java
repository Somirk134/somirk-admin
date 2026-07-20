package com.somirk.platform.core.monitor.service;

import com.somirk.platform.core.monitor.model.CacheStatsView;
import com.somirk.platform.core.monitor.model.CacheValueDetailView;

import java.util.List;

public interface CacheMonitorService {
    CacheStatsView stats();

    List<String> keys(String pattern);

    CacheValueDetailView value(String key);

    void delete(String key);
}
