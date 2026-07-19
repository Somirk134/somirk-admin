package com.somirk.platform.plugin.kernel.pf4j;

import jakarta.annotation.PreDestroy;
import org.pf4j.DefaultPluginManager;
import org.pf4j.PluginManager;
import org.pf4j.PluginState;
import org.pf4j.PluginWrapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Component
public class Pf4jPluginHost {
    private final Path pluginsRoot;
    private PluginManager pluginManager;

    public Pf4jPluginHost(@Value("${somirk.plugins.root:./plugins-runtime}") String pluginsRoot) {
        this.pluginsRoot = Path.of(pluginsRoot).toAbsolutePath().normalize();
    }

    public synchronized void initialize() throws Exception {
        Files.createDirectories(pluginsRoot);
        if (pluginManager == null) {
            pluginManager = new DefaultPluginManager(pluginsRoot);
        }
    }

    public synchronized String load(Path packagePath) {
        ensureManager();
        var pluginId = pluginManager.loadPlugin(packagePath);
        if (pluginId == null) {
            throw new IllegalStateException("PF4J 无法加载插件：" + packagePath);
        }
        return pluginId;
    }

    public synchronized void start(String pluginId) {
        ensureManager();
        var state = pluginManager.startPlugin(pluginId);
        if (state != PluginState.STARTED) {
            throw new IllegalStateException("插件未能启动，当前状态：" + state);
        }
    }

    public synchronized void stop(String pluginId) {
        ensureManager();
        var state = pluginManager.stopPlugin(pluginId);
        if (state != PluginState.STOPPED) {
            throw new IllegalStateException("插件未能停止，当前状态：" + state);
        }
    }

    public synchronized void unload(String pluginId) {
        ensureManager();
        if (!pluginManager.unloadPlugin(pluginId)) {
            throw new IllegalStateException("插件仍被依赖，无法卸载：" + pluginId);
        }
    }

    public synchronized PluginState runtimeState(String pluginId) {
        ensureManager();
        var wrapper = pluginManager.getPlugin(pluginId);
        return wrapper == null ? null : wrapper.getPluginState();
    }

    public synchronized List<PluginWrapper> wrappers() {
        ensureManager();
        return pluginManager.getPlugins();
    }

    public synchronized <T> List<T> extensions(Class<T> type, String pluginId) {
        ensureManager();
        return pluginManager.getExtensions(type, pluginId);
    }

    @PreDestroy
    void shutdown() {
        if (pluginManager != null) {
            pluginManager.stopPlugins();
        }
    }

    private void ensureManager() {
        if (pluginManager == null) {
            throw new IllegalStateException("PF4J 尚未初始化");
        }
    }
}
