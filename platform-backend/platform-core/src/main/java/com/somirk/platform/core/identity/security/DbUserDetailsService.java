package com.somirk.platform.core.identity.security;

import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.identity.service.IdentityService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class DbUserDetailsService implements UserDetailsService {
    private final IdentityService identityService;

    public DbUserDetailsService(IdentityService identityService) {
        this.identityService = identityService;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var user = identityService.findActiveUserByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("用户不存在或已停用：" + username));
        return new PlatformUserDetails(
                user.getId(),
                user.getUsername(),
                user.getPasswordHash(),
                user.getDisplayName(),
                user.getEmail(),
                true);
    }
}
