package com.somirk.platform.core.auth.oauth;

public record OAuthProfile(String openId, String unionId, String nickname, String avatar) {
}
