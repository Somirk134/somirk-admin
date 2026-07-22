package com.somirk.platform.core.profile;

import com.somirk.platform.shared.api.ApiExceptions;

import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.profile.model.PasswordChangeRequest;
import com.somirk.platform.core.profile.model.ProfileUpdateRequest;
import com.somirk.platform.core.profile.model.ProfileView;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class ProfileService {
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(SysUserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public ProfileView getProfile(UUID userId) {
        return toView(requireUser(userId));
    }

    @Transactional
    public ProfileView updateProfile(UUID userId, ProfileUpdateRequest request) {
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
        return toView(user);
    }

    @Transactional
    public void changePassword(UUID userId, PasswordChangeRequest request) {
        if (request.oldPassword() == null || request.oldPassword().isBlank()) {
            throw ApiExceptions.badRequest("请输入当前密码");
        }
        if (request.newPassword() == null || request.newPassword().length() < 6) {
            throw ApiExceptions.badRequest("新密码至少 6 位");
        }
        var user = requireUser(userId);
        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw ApiExceptions.badRequest("当前密码不正确");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setUpdatedAt(Instant.now());
        userMapper.update(user);
    }

    private SysUser requireUser(UUID userId) {
        var user = userMapper.selectOneById(userId);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            throw ApiExceptions.conflict("用户不存在或已停用");
        }
        return user;
    }

    private ProfileView toView(SysUser user) {
        return new ProfileView(
                user.getId().toString(),
                user.getUsername(),
                user.getDisplayName() == null ? "" : user.getDisplayName(),
                user.getEmail() == null ? "" : user.getEmail(),
                user.getPhone() == null ? "" : user.getPhone(),
                user.getAvatar() == null ? "" : user.getAvatar());
    }
}
