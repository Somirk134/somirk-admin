package com.somirk.platform.core.auth;

import com.somirk.platform.shared.api.ApiExceptions;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.auth.model.LoginConfig;
import com.somirk.platform.core.auth.model.RegisterConfig;
import com.somirk.platform.core.auth.model.RegisterRequest;
import com.somirk.platform.core.auth.support.AuthConfigSupport;
import com.somirk.platform.core.auth.support.PasswordPolicySupport;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class AuthService {
    private final AuthConfigSupport authConfigSupport;
    private final PasswordPolicySupport passwordPolicySupport;
    private final SysUserMapper userMapper;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            AuthConfigSupport authConfigSupport,
            PasswordPolicySupport passwordPolicySupport,
            SysUserMapper userMapper,
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder) {
        this.authConfigSupport = authConfigSupport;
        this.passwordPolicySupport = passwordPolicySupport;
        this.userMapper = userMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public String register(RegisterRequest request) {
        var config = authConfigSupport.registerConfig();
        if (!config.enabled()) {
            throw ApiExceptions.conflict("系统暂未开放注册");
        }

        var username = request.username().trim();
        if (userMapper.selectOneByQuery(QueryWrapper.create().where("username = ?", username)) != null) {
            throw ApiExceptions.conflict("用户名已存在");
        }
        passwordPolicySupport.validate(request.password());

        var userId = UUID.randomUUID();
        var user = new SysUser();
        user.setId(userId);
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(username);
        user.setStatus(config.needAudit() ? "PENDING" : "ACTIVE");
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        userMapper.insert(user);

        assignDefaultRole(userId, config);
        return config.needAudit() ? "needAudit" : "ok";
    }

    public RegisterConfig registerConfig() {
        return authConfigSupport.registerConfig();
    }

    public LoginConfig loginConfig() {
        return authConfigSupport.loginConfig();
    }

    private void assignDefaultRole(UUID userId, RegisterConfig config) {
        var roleCode = config.defaultRole() == null || config.defaultRole().isBlank()
                ? "user"
                : config.defaultRole().trim();
        var roles = jdbcTemplate.query(
                "SELECT id FROM sys_role WHERE code = ? LIMIT 1",
                (rs, rowNum) -> UUID.fromString(rs.getString("id")),
                roleCode);
        if (roles.isEmpty()) {
            return;
        }
        jdbcTemplate.update(
                "INSERT INTO sys_user_role(user_id, role_id) VALUES (?, ?)",
                userId.toString(),
                roles.get(0).toString());
    }
}
