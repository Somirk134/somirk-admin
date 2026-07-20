package com.somirk.platform.core.auth;

import com.somirk.platform.core.auth.model.RegisterConfig;
import com.somirk.platform.core.auth.model.RegisterRequest;
import com.somirk.platform.core.auth.support.AuthConfigSupport;
import com.somirk.platform.core.auth.support.PasswordPolicySupport;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private AuthConfigSupport authConfigSupport;
    @Mock
    private PasswordPolicySupport passwordPolicySupport;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private PasswordEncoder passwordEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(authConfigSupport, passwordPolicySupport, userMapper, jdbcTemplate, passwordEncoder);
    }

    @Test
    void registerCreatesPendingUserWhenAuditRequired() {
        when(authConfigSupport.registerConfig()).thenReturn(new RegisterConfig(true, true, "user"));
        when(userMapper.selectOneByQuery(any())).thenReturn(null);
        doNothing().when(passwordPolicySupport).validate(anyString());
        when(passwordEncoder.encode("secret1")).thenReturn("{bcrypt}hash");
        when(jdbcTemplate.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class), eq("user")))
                .thenReturn(java.util.List.of(UUID.randomUUID()));

        var result = authService.register(new RegisterRequest("demo_user", "secret1"));

        assertEquals("needAudit", result);
        var captor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).insert(captor.capture());
        assertEquals("PENDING", captor.getValue().getStatus());
        assertEquals("demo_user", captor.getValue().getDisplayName());
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(authConfigSupport.registerConfig()).thenReturn(RegisterConfig.defaults());
        when(userMapper.selectOneByQuery(any())).thenReturn(new SysUser());

        assertThrows(IllegalArgumentException.class, () -> authService.register(new RegisterRequest("demo_user", "secret1")));
    }

    @Test
    void registerRejectsWhenDisabled() {
        when(authConfigSupport.registerConfig()).thenReturn(new RegisterConfig(false, true, "user"));

        assertThrows(IllegalStateException.class, () -> authService.register(new RegisterRequest("demo_user", "secret1")));
    }
}
