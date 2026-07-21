package com.somirk.platform.core.security.satoken;

import cn.dev33.satoken.stp.StpUtil;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.identity.service.IdentityService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * 将 Sa-Token 登录态桥接到 Spring Security，供 @PreAuthorize 与现有业务代码复用。
 */
@Component
public class SaTokenAuthBridgeFilter extends OncePerRequestFilter {
    private final IdentityService identityService;

    public SaTokenAuthBridgeFilter(IdentityService identityService) {
        this.identityService = identityService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            if (StpUtil.isLogin()) {
                UUID userId = UUID.fromString(StpUtil.getLoginIdAsString());
                SysUser user = identityService.findActiveUserById(userId).orElse(null);
                if (user != null) {
                    var principal = new PlatformUserDetails(
                            user.getId(),
                            user.getUsername(),
                            user.getPasswordHash(),
                            user.getDisplayName(),
                            user.getEmail(),
                            true);
                    var authentication = new UsernamePasswordAuthenticationToken(
                            principal, null, principal.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
