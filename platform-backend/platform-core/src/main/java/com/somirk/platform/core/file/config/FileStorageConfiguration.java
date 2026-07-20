package com.somirk.platform.core.file.config;

import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
@EnableConfigurationProperties(FileStorageProperties.class)
public class FileStorageConfiguration implements WebMvcConfigurer {
    private final FileStorageProperties properties;
    private final ConfigJsonReader configJsonReader;

    public FileStorageConfiguration(FileStorageProperties properties, ConfigJsonReader configJsonReader) {
        this.properties = properties;
        this.configJsonReader = configJsonReader;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String configured = configJsonReader.text("storage", "localPath", properties.getUploadDir());
        Path dir = Path.of(configured == null || configured.isBlank() ? properties.getUploadDir() : configured)
                .toAbsolutePath()
                .normalize();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(dir.toUri().toString());
    }
}
