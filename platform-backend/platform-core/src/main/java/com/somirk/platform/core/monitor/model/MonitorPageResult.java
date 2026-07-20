package com.somirk.platform.core.monitor.model;

import java.util.List;

public record MonitorPageResult<T>(List<T> records, long total) {
}
