package com.somirk.platform.core.profile;

import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.identity.model.UserProfile;
import com.somirk.platform.core.profile.model.PasswordChangeRequest;
import com.somirk.platform.core.profile.model.ProfileUpdateRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class ProfileService {
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(SysUserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public Map<String, Object> getProfile(UUID userId) {
        var user = requireUser(userId);
        return toMap(user);
    }

    @Transactional
    public Map<String, Object> updateProfile(UUID userId, ProfileUpdateRequest request) {
        var user = requireUser(userId);
        if (request.displayName() != null && !request.displayName().isBlank()) {
            user.setDisplayName(request.displayName().trim());
        }
        if (request.email() != null) {
            user.setEmail(request.email().isBlank() ? null : request.email().trim());
        }
        if (request.phone() != null) {
            user.setPhone(request.phone().isBlank() ? null : request.phone().trim());
        }
        if (request.avatar() != null) {
            user.setAvatar(request.avatar().isBlank() ? null : request.avatar().trim());
        }
        user.setUpdatedAt(Instant.now());
        userMapper.update(user);
        return toMap(user);
    }

    @Transactional
    public void changePassword(UUID userId, PasswordChangeRequest request) {
        if (request.oldPassword() == null || request.oldPassword().isBlank()) {
            throw new IllegalArgumentException("请输入当前密码");
        }
        if (request.newPassword() == null || request.newPassword().length() < 6) {
            throw new IllegalArgumentException("新密码至少 6 位");
        }
        var user = requireUser(userId);
        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("当前密码不正确");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setUpdatedAt(Instant.now());
        userMapper.update(user);
    }

    private SysUser requireUser(UUID userId) {
        var user = userMapper.selectOneById(userId);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            throw new IllegalStateException("用户不存在或已停用");
        }
        return user;
    }

    private Map<String, Object> toMap(SysUser user) {
        return Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "displayName", user.getDisplayName(),
                "email", user.getEmail() == null ? "" : user.getEmail(),
                "phone", user.getPhone() == null ? "" : user.getPhone(),
                "avatar", user.getAvatar() == null ? "" : user.getAvatar());
    }

    public UserProfile toUserProfile(SysUser user) {
        return new UserProfile(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getEmail(),
                user.getPhone(),
                user.getAvatar());
    }
}
