package com.somirk.platform.plugin.demo;

import com.somirk.platform.plugin.api.PlatformContribution;
import com.somirk.platform.plugin.api.WidgetContribution;
import org.pf4j.Extension;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Extension
public class DemoContribution implements PlatformContribution {
    @Override
    public List<WidgetContribution> widgets() {
        return List.of(new WidgetContribution("demo-health", "示例插件状态", "DemoHealthWidget", 4, 2));
    }

    @Override
    public Map<String, Object> data() {
        return Map.of("message", "Somirk Demo Plugin is running", "generatedAt", Instant.now().toString());
    }
}
