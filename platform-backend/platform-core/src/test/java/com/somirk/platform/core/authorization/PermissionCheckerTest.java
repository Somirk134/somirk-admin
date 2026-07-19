package com.somirk.platform.core.authorization;

import com.somirk.platform.core.authorization.service.PermissionService;
import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.shared.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermissionCheckerTest {
    private static final UUID USER_ID = UUID.fromString("0190f6c4-6200-7000-8000-000000000101");
    private static final UUID TENANT_ID = UUID.fromString("0190f6c4-6200-7000-8000-000000000001");

    @Mock
    private PermissionService permissionService;

    @InjectMocks
    private PermissionChecker permissionChecker;

    private TenantContext.Scope tenantScope;

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
        if (tenantScope != null) {
            tenantScope.close();
            tenantScope = null;
        }
    }

    @Test
    void checksPermissionAtRequestTime() {
        bindContext();
        when(permissionService.hasPermission(USER_ID, TENANT_ID, "file:upload")).thenReturn(true);

        assertThat(permissionChecker.check("file:upload")).isTrue();
    }

    @Test
    void rejectsWhenUnauthenticated() {
        assertThat(permissionChecker.check("file:upload")).isFalse();
    }

    private void bindContext() {
        var principal = new PlatformUserDetails(USER_ID, "admin", "hash", "管理员", "admin@somirk.dev", true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, "n/a", List.of()));
        tenantScope = TenantContext.bind(TENANT_ID);
    }
}
