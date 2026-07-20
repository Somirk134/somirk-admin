package com.somirk.platform.core.monitor.service;

import com.somirk.platform.core.monitor.model.ServerCpuInfoView;
import com.somirk.platform.core.monitor.model.ServerDiskInfoView;
import com.somirk.platform.core.monitor.model.ServerInfoView;
import com.somirk.platform.core.monitor.model.ServerJvmInfoView;
import com.somirk.platform.core.monitor.model.ServerMemoryInfoView;
import com.somirk.platform.core.monitor.model.ServerSysInfoView;
import com.somirk.platform.core.monitor.support.MonitorSupport;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.net.InetAddress;
import java.nio.file.FileStore;
import java.nio.file.FileSystems;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Locale;

@Service
public class ServerMonitorService {
    public ServerInfoView info() {
        var os = ManagementFactory.getOperatingSystemMXBean();
        var runtime = ManagementFactory.getRuntimeMXBean();
        var memory = ManagementFactory.getMemoryMXBean();
        var heap = memory.getHeapMemoryUsage();
        var nonHeap = memory.getNonHeapMemoryUsage();

        var cpu = new ServerCpuInfoView(
                os.getName() == null ? "Unknown" : os.getName(),
                System.getProperty("os.arch", "unknown"),
                os.getAvailableProcessors(),
                resolveCpuLoad(os));

        var memoryInfo = new ServerMemoryInfoView(
                formatBytes(heap.getInit()),
                formatBytes(heap.getUsed()),
                formatBytes(heap.getMax()),
                formatBytes(nonHeap.getUsed()));

        var startInstant = Instant.ofEpochMilli(runtime.getStartTime());
        var jvm = new ServerJvmInfoView(
                runtime.getVmName() == null ? "JVM" : runtime.getVmName(),
                runtime.getVmVersion() == null ? System.getProperty("java.version", "") : runtime.getVmVersion(),
                MonitorSupport.formatMonitorDateTime(startInstant),
                formatUptime(runtime.getUptime()));

        var sys = resolveSys(os.getName(), os.getVersion());
        return new ServerInfoView(cpu, memoryInfo, jvm, sys, resolveDisks());
    }

    private double resolveCpuLoad(OperatingSystemMXBean os) {
        double load = os.getSystemLoadAverage();
        if (load >= 0) {
            return roundLoad(load);
        }
        try {
            if (os instanceof com.sun.management.OperatingSystemMXBean extended) {
                double process = extended.getProcessCpuLoad();
                double system = extended.getCpuLoad();
                if (system >= 0) {
                    return roundLoad(system * os.getAvailableProcessors());
                }
                if (process >= 0) {
                    return roundLoad(process * os.getAvailableProcessors());
                }
            }
        } catch (Exception ignored) {
            // keep fallback
        }
        return 0;
    }

    private ServerSysInfoView resolveSys(String osName, String osVersion) {
        String hostName = "localhost";
        String hostAddress = "127.0.0.1";
        try {
            var local = InetAddress.getLocalHost();
            hostName = local.getHostName();
            hostAddress = local.getHostAddress();
        } catch (Exception ignored) {
            // keep defaults
        }
        return new ServerSysInfoView(
                hostName,
                hostAddress,
                osName == null ? System.getProperty("os.name", "Unknown") : osName,
                osVersion == null ? System.getProperty("os.version", "") : osVersion);
    }

    private java.util.List<ServerDiskInfoView> resolveDisks() {
        var disks = new ArrayList<ServerDiskInfoView>();
        for (var root : FileSystems.getDefault().getRootDirectories()) {
            try {
                FileStore store = java.nio.file.Files.getFileStore(root);
                long total = store.getTotalSpace();
                long usable = store.getUsableSpace();
                if (total <= 0) {
                    continue;
                }
                long used = Math.max(0, total - usable);
                double usedPercent = ((double) used / (double) total) * 100.0;
                disks.add(new ServerDiskInfoView(
                        root.toString(),
                        formatBytes(total),
                        formatBytes(usable),
                        formatBytes(used),
                        String.format(Locale.ROOT, "%.2f", usedPercent)));
            } catch (Exception ignored) {
                // skip inaccessible roots
            }
        }
        if (disks.isEmpty()) {
            disks.add(new ServerDiskInfoView("/", "0 MB", "0 MB", "0 MB", "0.00"));
        }
        return disks;
    }

    private double roundLoad(double load) {
        if (load < 0) {
            return 0;
        }
        return Math.round(load * 100.0) / 100.0;
    }

    private String formatUptime(long uptimeMs) {
        var duration = Duration.ofMillis(uptimeMs);
        long days = duration.toDays();
        long hours = duration.toHours() % 24;
        long minutes = duration.toMinutes() % 60;
        if (days > 0) {
            return days + "天 " + hours + "小时 " + minutes + "分钟";
        }
        if (hours > 0) {
            return hours + "小时 " + minutes + "分钟";
        }
        return minutes + "分钟";
    }

    private String formatBytes(long bytes) {
        if (bytes < 0) {
            return "未知";
        }
        double value = bytes;
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        int idx = 0;
        while (value >= 1024 && idx < units.length - 1) {
            value /= 1024;
            idx++;
        }
        return String.format(Locale.ROOT, "%.2f %s", value, units[idx]);
    }
}
