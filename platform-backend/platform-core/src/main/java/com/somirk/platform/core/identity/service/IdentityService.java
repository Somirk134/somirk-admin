package com.somirk.platform.core.identity.service;

import com.somirk.platform.shared.api.ApiExceptions;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.identity.model.UserProfile;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class IdentityService {
    private final SysUserMapper userMapper;

    public IdentityService(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public Optional<SysUser> findUserByUsername(String username) {
        return Optional.ofNullable(userMapper.selectOneByQuery(QueryWrapper.create()
                .where("username = ?", username)));
    }

    public Optional<SysUser> findActiveUserByUsername(String username) {
        return findUserByUsername(username).filter(user -> "ACTIVE".equals(user.getStatus()));
    }

    public Optional<SysUser> findActiveUserById(UUID userId) {
        return Optional.ofNullable(userMapper.selectOneByQuery(QueryWrapper.create()
                .where("id = ?", userId)
                .and("status = ?", "ACTIVE")));
    }

    public UserProfile requireUserProfile(UUID userId) {
        return findActiveUserById(userId)
                .map(user -> new UserProfile(
                        user.getId(),
                        user.getUsername(),
                        user.getDisplayName(),
                        user.getEmail(),
                        user.getPhone(),
                        user.getAvatar()))
                .orElseThrow(() -> ApiExceptions.unauthorized("会话用户不存在或已停用"));
    }
}
