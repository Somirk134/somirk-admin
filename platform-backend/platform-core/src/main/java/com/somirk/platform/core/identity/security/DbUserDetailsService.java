package com.somirk.platform.core.identity.security;

import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.identity.service.IdentityService;
import org.springframework.security.authentication.DisabledException;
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
        var user = identityService.findUserByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("用户不存在：" + username));
        if ("PENDING".equals(user.getStatus())) {
            throw new DisabledException("账号待审核，请等待管理员审核通过后再登录");
        }
        if ("REJECTED".equals(user.getStatus())) {
            throw new DisabledException("账号审核未通过，请联系管理员");
        }
        if (Boolean.TRUE.equals(user.getQuit())) {
            throw new DisabledException("账号已离职，无法登录");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new DisabledException("账号已停用，请联系管理员");
        }
        return new PlatformUserDetails(
                user.getId(),
                user.getUsername(),
                user.getPasswordHash(),
                user.getDisplayName(),
                user.getEmail(),
                true);
    }
}
