package com.somirk.platform.core.identity.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan({
        "com.somirk.platform.core.identity.mapper",
        "com.somirk.platform.core.navigation.mapper",
        "com.somirk.platform.core.authorization.mapper",
        "com.somirk.platform.core.system.mapper",
        "com.somirk.platform.core.codegen.mapper",
        "com.somirk.platform.core.configgroup.mapper",
        "com.somirk.platform.core.file.mapper",
        "com.somirk.platform.core.message.mapper",
        "com.somirk.platform.core.monitor.mapper",
        "com.somirk.platform.core.auth.oauth.mapper",
        "com.somirk.platform.core.integration.payment.mapper"
})
public class IdentityMyBatisConfiguration {
}
