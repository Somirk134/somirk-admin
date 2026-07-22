package com.somirk.platform.core.auth.oauth;

import com.somirk.platform.shared.api.ApiExceptions;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.auth.oauth.entity.SysUserOauth;
import com.somirk.platform.core.auth.oauth.mapper.SysUserOauthMapper;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.identity.service.IdentityService;
import com.somirk.platform.core.security.satoken.SaTokenDynamicConfigurer;
import com.somirk.platform.core.security.satoken.SaTokenSupport;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OAuthLoginService {
    private final WeChatOAuthClient weChatOAuthClient;
    private final AlipayOAuthClient alipayOAuthClient;
    private final GitHubOAuthClient gitHubOAuthClient;
    private final OAuthStateService stateService;
    private final SysUserOauthMapper oauthMapper;
    private final SysUserMapper userMapper;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final SaTokenDynamicConfigurer saTokenDynamicConfigurer;

    public OAuthLoginService(
            WeChatOAuthClient weChatOAuthClient,
            AlipayOAuthClient alipayOAuthClient,
            GitHubOAuthClient gitHubOAuthClient,
            OAuthStateService stateService,
            SysUserOauthMapper oauthMapper,
            SysUserMapper userMapper,
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            SaTokenDynamicConfigurer saTokenDynamicConfigurer) {
        this.weChatOAuthClient = weChatOAuthClient;
        this.alipayOAuthClient = alipayOAuthClient;
        this.gitHubOAuthClient = gitHubOAuthClient;
        this.stateService = stateService;
        this.oauthMapper = oauthMapper;
        this.userMapper = userMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.saTokenDynamicConfigurer = saTokenDynamicConfigurer;
    }

    public List<Map<String, Object>> providers() {
        return List.of(
                Map.of("provider", "wechat", "enabled", weChatOAuthClient.enabled(), "label", "微信"),
                Map.of("provider", "alipay", "enabled", alipayOAuthClient.enabled(), "label", "支付宝"),
                Map.of("provider", "github", "enabled", gitHubOAuthClient.enabled(), "label", "GitHub"));
    }

    public Map<String, String> authorize(String provider, String redirectUri, HttpServletRequest request) {
        String frontend = redirectUri == null || redirectUri.isBlank() ? "/" : redirectUri;
        String state = stateService.createState(normalize(provider) + "|" + frontend);
        String callback = request.getScheme() + "://" + request.getServerName()
                + ((request.getServerPort() == 80 || request.getServerPort() == 443) ? "" : ":" + request.getServerPort())
                + "/api/v1/auth/oauth/callback/" + normalize(provider);
        String url = switch (normalize(provider)) {
            case "wechat" -> weChatOAuthClient.buildAuthorizeUrl(callback, state);
            case "alipay" -> alipayOAuthClient.buildAuthorizeUrl(callback, state);
            case "github" -> gitHubOAuthClient.buildAuthorizeUrl(callback, state);
            default -> throw ApiExceptions.badRequest("不支持的登录方式");
        };
        return Map.of("authorizeUrl", url, "state", state);
    }

    @Transactional
    public String callback(String provider, String code, String state, HttpServletRequest request) {
        String saved = stateService.consumeRedirectUri(state);
        String expectedProvider;
        String frontendRedirect;
        int split = saved.indexOf('|');
        if (split >= 0) {
            expectedProvider = saved.substring(0, split);
            frontendRedirect = saved.substring(split + 1);
        } else {
            expectedProvider = provider;
            frontendRedirect = saved;
        }
        if (!normalize(provider).equals(normalize(expectedProvider))) {
            throw ApiExceptions.badRequest("OAuth state 与渠道不匹配");
        }
        OAuthProfile profile = switch (normalize(provider)) {
            case "wechat" -> weChatOAuthClient.exchangeCode(code);
            case "alipay" -> alipayOAuthClient.exchangeCode(code);
            case "github" -> gitHubOAuthClient.exchangeCode(code);
            default -> throw ApiExceptions.badRequest("不支持的登录方式");
        };
        if (profile.openId() == null || profile.openId().isBlank()) {
            throw ApiExceptions.conflict("未能获取第三方用户标识");
        }
        SysUser user = resolveOrCreateUser(normalize(provider), profile);
        var principal = toPrincipal(user);
        String token = "";
        try {
            saTokenDynamicConfigurer.apply();
            token = SaTokenSupport.login(principal, request);
        } catch (Exception ignored) {
        }
        if (frontendRedirect == null || frontendRedirect.isBlank()) {
            frontendRedirect = "/";
        }
        var builder = UriComponentsBuilder.fromUriString(frontendRedirect)
                .replaceQueryParam("oauth", "ok")
                .replaceQueryParam("provider", provider);
        if (!token.isBlank()) {
            builder.replaceQueryParam(StpUtil.getTokenName(), token);
        }
        return builder.build().toUriString();
    }

    private SysUser resolveOrCreateUser(String provider, OAuthProfile profile) {
        var bind = oauthMapper.selectOneByQuery(QueryWrapper.create()
                .where("provider = ?", provider)
                .and("open_id = ?", profile.openId()));
        if (bind != null) {
            var user = userMapper.selectOneById(bind.getUserId());
            if (user == null) {
                throw ApiExceptions.conflict("绑定用户不存在");
            }
            if ("PENDING".equalsIgnoreCase(user.getStatus())) {
                throw ApiExceptions.conflict("账号待审核");
            }
            return user;
        }
        var userId = UUID.randomUUID();
        var user = new SysUser();
        user.setId(userId);
        String prefix = switch (provider) {
            case "wechat" -> "wx_";
            case "alipay" -> "ali_";
            default -> "gh_";
        };
        String suffix = profile.openId().length() > 12
                ? profile.openId().substring(profile.openId().length() - 12)
                : profile.openId();
        user.setUsername(prefix + suffix);
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setDisplayName(profile.nickname() == null || profile.nickname().isBlank()
                ? user.getUsername() : profile.nickname());
        user.setAvatar(profile.avatar());
        user.setStatus("ACTIVE");
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        userMapper.insert(user);

        var oauth = new SysUserOauth();
        oauth.setId(UUID.randomUUID());
        oauth.setUserId(userId);
        oauth.setProvider(provider);
        oauth.setOpenId(profile.openId());
        oauth.setUnionId(profile.unionId());
        oauth.setCreatedAt(Instant.now());
        oauthMapper.insert(oauth);

        var roles = jdbcTemplate.query(
                "SELECT id FROM sys_role WHERE code = ? LIMIT 1",
                (rs, i) -> UUID.fromString(rs.getString("id")),
                "user");
        if (!roles.isEmpty()) {
            jdbcTemplate.update(
                    "INSERT INTO sys_user_role(user_id, role_id) VALUES (?, ?)",
                    userId.toString(),
                    roles.get(0).toString());
        }
        return user;
    }

    private PlatformUserDetails toPrincipal(SysUser user) {
        return new PlatformUserDetails(
                user.getId(),
                user.getUsername(),
                user.getPasswordHash(),
                user.getDisplayName(),
                user.getEmail(),
                "ACTIVE".equalsIgnoreCase(user.getStatus()));
    }

    private static String normalize(String provider) {
        return provider == null ? "" : provider.trim().toLowerCase();
    }
}
