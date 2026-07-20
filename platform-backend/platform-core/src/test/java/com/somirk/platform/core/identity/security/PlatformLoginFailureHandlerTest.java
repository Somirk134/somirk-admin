package com.somirk.platform.core.identity.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlatformLoginFailureHandlerTest {
    @Test
    void resolvesDisabledMessage() {
        var message = PlatformLoginFailureHandler.resolveMessage(
                new DisabledException("账号待审核，请等待管理员审核通过后再登录"));
        assertEquals("账号待审核，请等待管理员审核通过后再登录", message);
    }

    @Test
    void resolvesDefaultMessage() {
        var message = PlatformLoginFailureHandler.resolveMessage(new BadCredentialsException("bad"));
        assertEquals("bad", message);
    }
}
