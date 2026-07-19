package com.somirk.platform.core.identity.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan({
        "com.somirk.platform.core.identity.mapper",
        "com.somirk.platform.core.navigation.mapper",
        "com.somirk.platform.core.authorization.mapper",
        "com.somirk.platform.core.system.mapper"
})
public class IdentityMyBatisConfiguration {
}
