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
                roundLoad(os.getSystemLoadAverage()));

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
                long free = store.getUnallocatedSpace();
                if (total <= 0) {
                    continue;
                }
                double usedPercent = ((double) (total - usable) / (double) total) * 100.0;
                disks.add(new ServerDiskInfoView(
                        root.toString(),
                        formatBytes(total),
                        formatBytes(free),
                        formatBytes(usable),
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

    private String formatBytes(long bytes) {
        if (bytes < 0) {
            return "0 MB";
        }
        double mb = bytes / (1024.0 * 1024.0);
        if (mb >= 1024) {
            return String.format(Locale.ROOT, "%.0f GB", mb / 1024.0);
        }
        return String.format(Locale.ROOT, "%.0f MB", mb);
    }

    private String formatUptime(long uptimeMs) {
        var duration = Duration.ofMillis(Math.max(uptimeMs, 0));
        long days = duration.toDays();
        long hours = duration.minusDays(days).toHours();
        if (days > 0) {
            return days + "天 " + hours + "小时";
        }
        long minutes = duration.minusHours(hours).toMinutes();
        if (hours > 0) {
            return hours + "小时 " + minutes + "分钟";
        }
        return minutes + "分钟";
    }
}
