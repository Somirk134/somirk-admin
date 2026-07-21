package com.somirk.platform.dashboard;

import cn.dev33.satoken.stp.StpUtil;
import com.somirk.platform.core.dashboard.OnlineSessionCounter;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RedisOnlineSessionCounter implements OnlineSessionCounter {
    @Override
    public int count() {
        try {
            List<String> tokens = StpUtil.searchTokenValue("", 0, -1, false);
            return tokens == null ? 0 : tokens.size();
        } catch (Exception ex) {
            return 0;
        }
    }
}
