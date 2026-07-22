package com.somirk.platform.core.identity.security;

record LoginSuccessView(boolean authenticated, String token, LoginSuccessUserView user) {
}
