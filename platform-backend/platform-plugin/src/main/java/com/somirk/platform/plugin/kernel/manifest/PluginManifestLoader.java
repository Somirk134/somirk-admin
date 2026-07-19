package com.somirk.platform.plugin.kernel.manifest;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.somirk.platform.plugin.kernel.model.PluginPermissionDeclaration;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;

@Component
public class PluginManifestLoader {
    private static final String MANIFEST_NAME = "plugin.json";
    private final ObjectMapper objectMapper;

    public PluginManifestLoader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public PluginManifestDocument load(Path packagePath) throws IOException {
        try (var jar = new JarFile(packagePath.toFile())) {
            var entry = jar.getJarEntry(MANIFEST_NAME);
            if (entry == null) {
                throw new IllegalArgumentException("插件包缺少 " + MANIFEST_NAME);
            }
            try (InputStream input = jar.getInputStream(entry)) {
                return objectMapper.readValue(input, PluginManifestDocument.class);
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PluginManifestDocument {
        public String id;
        public String name;
        public String version;
        public String platformApi;
        public String backend;
        public String frontend;
        public String migration;
        public String navigation;
        public List<Object> permissions = List.of();

        public List<PluginPermissionDeclaration> permissionDeclarations() {
            var declarations = new ArrayList<PluginPermissionDeclaration>();
            for (var item : permissions) {
                if (item instanceof String code) {
                    declarations.add(new PluginPermissionDeclaration(code, code, "API"));
                    continue;
                }
                if (item instanceof java.util.Map<?, ?> map) {
                    var code = String.valueOf(map.get("code"));
                    var name = map.get("name") == null ? code : String.valueOf(map.get("name"));
                    var type = map.get("type") == null ? "API" : String.valueOf(map.get("type"));
                    declarations.add(new PluginPermissionDeclaration(code, name, type));
                }
            }
            return declarations;
        }
    }
}
