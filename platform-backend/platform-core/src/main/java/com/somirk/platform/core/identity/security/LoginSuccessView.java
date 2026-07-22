package com.somirk.platform.core.identity.security;

import java.util.Map;

record LoginSuccessView(
        boolean authenticated,
        String token,
        Map<String, String> user) {
}
