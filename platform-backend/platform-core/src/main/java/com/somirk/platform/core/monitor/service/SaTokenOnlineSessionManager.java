package com.somirk.platform.core.monitor.service;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import com.somirk.platform.core.monitor.model.OnlineUserView;
import com.somirk.platform.core.monitor.support.MonitorSupport;
import com.somirk.platform.core.security.satoken.SaTokenSupport;
import com.somirk.platform.shared.session.SessionAttributes;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Component
@Primary
public class SaTokenOnlineSessionManager implements OnlineSessionManager {
    @Override
    public List<OnlineUserView> listOnlineUsers() {
        List<String> tokens;
        try {
            tokens = StpUtil.searchTokenValue("", 0, -1, false);
        } catch (Exception ex) {
            return List.of();
        }
        if (tokens == null || tokens.isEmpty()) {
            return List.of();
        }

        var users = new ArrayList<OnlineUserView>();
        for (String token : tokens) {
            if (token == null || token.isBlank()) {
                continue;
            }
            try {
                Object loginId = StpUtil.getLoginIdByToken(token);
                if (loginId == null) {
                    continue;
                }
                SaSession session = StpUtil.getTokenSessionByToken(token);
                var loginName = SaTokenSupport.readSessionText(session, SessionAttributes.LOGIN_NAME);
                if (loginName.isBlank()) {
                    loginName = String.valueOf(loginId);
                }
                var createTime = Instant.ofEpochMilli(session.getCreateTime());
                users.add(new OnlineUserView(
                        token,
                        token,
                        loginName,
                        defaultText(SaTokenSupport.readSessionText(session, SessionAttributes.DEPT_NAME), "-"),
                        defaultText(SaTokenSupport.readSessionText(session, SessionAttributes.LOGIN_IP), ""),
                        defaultText(SaTokenSupport.readSessionText(session, SessionAttributes.LOGIN_LOCATION), "未知"),
                        defaultText(SaTokenSupport.readSessionText(session, SessionAttributes.BROWSER), "Unknown"),
                        defaultText(SaTokenSupport.readSessionText(session, SessionAttributes.OS), "Unknown"),
                        1,
                        defaultText(SaTokenSupport.readSessionText(session, SessionAttributes.LOGIN_TIME),
                                MonitorSupport.formatMonitorDateTime(createTime)),
                        MonitorSupport.formatMonitorDateTime(createTime)));
            } catch (Exception ignored) {
                // 过期或无效 token 忽略
            }
        }
        users.sort(Comparator.comparing(OnlineUserView::loginTime).reversed());
        return users;
    }

    @Override
    public void kick(String tokenId) {
        if (tokenId == null || tokenId.isBlank()) {
            return;
        }
        try {
            StpUtil.logoutByTokenValue(tokenId);
        } catch (Exception ignored) {
            // no-op
        }
    }

    private static String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
