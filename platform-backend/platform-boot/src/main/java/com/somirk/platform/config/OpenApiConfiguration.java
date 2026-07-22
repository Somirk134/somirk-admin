package com.somirk.platform.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {
    @Bean
    OpenAPI somirkOpenApi(@Value("${somirk.platform.version:0.1.0}") String version) {
        var authScheme = new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER)
                .name("Authorization")
                .description("Sa-Token 登录后返回的 token，放入 Authorization 请求头");
        return new OpenAPI()
                .info(new Info()
                        .title("Somirk Admin API")
                        .version(version)
                        .description("Somirk 后台管理平台 REST API。成功响应由 ApiResponse 包装为 { data, traceId, timestamp }。"))
                .components(new Components().addSecuritySchemes("Authorization", authScheme))
                .addSecurityItem(new SecurityRequirement().addList("Authorization"));
    }
}
