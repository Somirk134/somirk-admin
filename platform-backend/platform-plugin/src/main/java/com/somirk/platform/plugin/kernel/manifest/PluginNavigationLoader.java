package com.somirk.platform.plugin.kernel.manifest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.somirk.platform.plugin.kernel.model.PluginNavigationDefinition;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarFile;

@Component
public class PluginNavigationLoader {
    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

    public List<PluginNavigationDefinition> load(Path packagePath, String navigationPath) throws IOException {
        if (navigationPath == null || navigationPath.isBlank()) {
            return List.of();
        }
        try (var jar = new JarFile(packagePath.toFile())) {
            var entry = jar.getJarEntry(normalizeEntry(navigationPath));
            if (entry == null) {
                return List.of();
            }
            try (InputStream input = jar.getInputStream(entry)) {
                var root = yamlMapper.readValue(input, NavigationRoot.class);
                return root == null || root.items == null ? List.of() : root.items;
            }
        }
    }

    private String normalizeEntry(String path) {
        return path.startsWith("/") ? path.substring(1) : path;
    }

    public static class NavigationRoot {
        public List<PluginNavigationDefinition> items;
    }
}
