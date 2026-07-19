package com.somirk.platform.core.identity.security;

import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.service.IdentityService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DbUserDetailsServiceTest {
    private static final UUID USER_ID = UUID.fromString("0190f6c4-6200-7000-8000-000000000101");

    @Mock
    private IdentityService identityService;

    @InjectMocks
    private DbUserDetailsService userDetailsService;

    @Test
    void loadsActiveUserWithoutFixedPermissions() {
        var user = new SysUser();
        user.setId(USER_ID);
        user.setUsername("admin");
        user.setPasswordHash("{bcrypt}hash");
        user.setDisplayName("平台管理员");
        user.setEmail("admin@somirk.dev");
        user.setStatus("ACTIVE");

        when(identityService.findActiveUserByUsername("admin")).thenReturn(Optional.of(user));

        var details = (com.somirk.platform.core.identity.model.PlatformUserDetails) userDetailsService.loadUserByUsername("admin");

        assertThat(details.getUserId()).isEqualTo(USER_ID);
        assertThat(details.getUsername()).isEqualTo("admin");
        assertThat(details.getAuthorities()).isEmpty();
    }

    @Test
    void rejectsUnknownUser() {
        when(identityService.findActiveUserByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("ghost"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("ghost");
    }
}
