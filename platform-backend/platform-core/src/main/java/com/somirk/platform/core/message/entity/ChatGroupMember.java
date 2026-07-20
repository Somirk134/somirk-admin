package com.somirk.platform.core.message.entity;

import com.mybatisflex.annotation.Table;

import java.util.UUID;

@Table("chat_group_member")
public class ChatGroupMember {
    private UUID groupId;
    private UUID userId;

    public UUID getGroupId() { return groupId; }
    public void setGroupId(UUID groupId) { this.groupId = groupId; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
}
