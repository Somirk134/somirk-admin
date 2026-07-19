package com.somirk.platform.plugin.kernel.bootstrap;

import com.somirk.platform.plugin.kernel.lifecycle.PluginLifecycleManager;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class PluginBootstrapper implements ApplicationRunner {
    private final PluginLifecycleManager lifecycleManager;

    public PluginBootstrapper(PluginLifecycleManager lifecycleManager) {
        this.lifecycleManager = lifecycleManager;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        lifecycleManager.recoverOnStartup();
    }
}
