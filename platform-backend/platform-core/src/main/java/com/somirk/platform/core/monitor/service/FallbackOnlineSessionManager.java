package com.somirk.platform.core.monitor.service;

import com.somirk.platform.core.monitor.model.OnlineUserView;

import java.util.List;

public class FallbackOnlineSessionManager implements OnlineSessionManager {
    @Override
    public List<OnlineUserView> listOnlineUsers() {
        return List.of();
    }

    @Override
    public void kick(String tokenId) {
        // no-op when session backend is unavailable (e.g. unit tests)
    }
}
