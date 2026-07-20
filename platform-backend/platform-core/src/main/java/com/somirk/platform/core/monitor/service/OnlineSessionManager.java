package com.somirk.platform.core.monitor.service;

import com.somirk.platform.core.monitor.model.OnlineUserView;

import java.util.List;

public interface OnlineSessionManager {
    List<OnlineUserView> listOnlineUsers();

    void kick(String tokenId);
}
