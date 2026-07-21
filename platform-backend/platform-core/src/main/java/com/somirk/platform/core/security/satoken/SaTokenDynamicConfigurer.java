package com.somirk.platform.core.security.satoken;

import cn.dev33.satoken.config.SaTokenConfig;
import cn.dev33.satoken.stp.StpUtil;
import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

@Component
public class SaTokenDynamicConfigurer {
    private final ConfigJsonReader configReader;

    public SaTokenDynamicConfigurer(ConfigJsonReader configReader) {
        this.configReader = configReader;
    }

    @PostConstruct
    public void init() {
        apply();
    }

    public void apply() {
        try {
            SaTokenConfig config = StpUtil.getStpLogic().getConfigOrGlobal();
            if (config == null) {
                return;
            }
            String tokenName = configReader.text("security", "tokenName", "Authorization");
            long timeout = configReader.intVal("security", "tokenTimeout", 86400);
            long activeTimeout = configReader.intVal("security", "tokenActiveTimeout", 86400);
            boolean concurrent = configReader.bool("security", "tokenIsConcurrent",
                    configReader.bool("security", "concurrentLogin", true));
            boolean share = configReader.bool("security", "tokenIsShare", true);
            String style = configReader.text("security", "tokenStyle", "uuid");
            boolean readHeader = configReader.bool("security", "tokenIsReadHeader", true);
            boolean isLog = configReader.bool("security", "tokenIsLog", false);
            boolean isPrint = configReader.bool("security", "tokenIsPrint", true);

            config.setTokenName(tokenName);
            config.setTimeout(timeout);
            config.setActiveTimeout(activeTimeout);
            config.setIsConcurrent(concurrent);
            config.setIsShare(share);
            config.setTokenStyle(style);
            config.setIsReadHeader(readHeader);
            config.setIsLog(isLog);
            config.setIsPrint(isPrint);
        } catch (Exception ignored) {
            // Sa-Token 未就绪时忽略
        }
    }
}
