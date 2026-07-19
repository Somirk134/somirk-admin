package com.somirk.platform.core.authorization.resolver;

import com.somirk.platform.core.authorization.cache.PermissionCache;
import com.somirk.platform.core.authorization.model.PermissionGrant;
import com.somirk.platform.core.authorization.model.PermissionSubject;
import com.somirk.platform.core.authorization.model.PermissionType;
import com.somirk.platform.core.authorization.repository.PermissionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermissionResolverTest {
    private static final UUID USER_ID = UUID.fromString("0190f6c4-6200-7000-8000-000000000101");
    private static final UUID TENANT_ID = UUID.fromString("0190f6c4-6200-7000-8000-000000000001");

    @Mock
    private PermissionRepository permissionRepository;

    @Mock
    private PermissionCache permissionCache;

    @InjectMocks
    private PermissionResolver permissionResolver;

    @Test
    void usesCacheBeforeRepository() {
        var grants = List.of(new PermissionGrant("workbench:read", PermissionType.MENU));
        when(permissionCache.get(new PermissionSubject(USER_ID, TENANT_ID))).thenReturn(Optional.of(grants));

        var resolved = permissionResolver.resolveGrants(USER_ID, TENANT_ID);

        assertThat(resolved).isEqualTo(grants);
        verify(permissionRepository, times(0)).findGrantsByUserAndTenant(USER_ID, TENANT_ID);
    }

    @Test
    void loadsFromRepositoryOnCacheMiss() {
        var grants = List.of(new PermissionGrant("file:upload", PermissionType.API));
        when(permissionCache.get(new PermissionSubject(USER_ID, TENANT_ID))).thenReturn(Optional.empty());
        when(permissionRepository.findGrantsByUserAndTenant(USER_ID, TENANT_ID)).thenReturn(grants);

        var resolved = permissionResolver.resolveGrants(USER_ID, TENANT_ID);

        assertThat(resolved).isEqualTo(grants);
        verify(permissionCache).put(new PermissionSubject(USER_ID, TENANT_ID), grants);
    }
}
