package com.somirk.platform.core.monitor.model;

import java.util.List;

public record ServerInfoView(
        ServerCpuInfoView cpu,
        ServerMemoryInfoView memory,
        ServerJvmInfoView jvm,
        ServerSysInfoView sys,
        List<ServerDiskInfoView> disks) {
}
