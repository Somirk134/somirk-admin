package com.somirk.platform.core.message.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.message.entity.ChatGroup;
import com.somirk.platform.core.message.entity.ChatGroupMember;
import com.somirk.platform.core.message.entity.ChatGroupMessage;
import com.somirk.platform.core.message.entity.ChatMessage;
import com.somirk.platform.core.message.mapper.ChatGroupMapper;
import com.somirk.platform.core.message.mapper.ChatGroupMemberMapper;
import com.somirk.platform.core.message.mapper.ChatGroupMessageMapper;
import com.somirk.platform.core.message.mapper.ChatMessageMapper;
import com.somirk.platform.core.message.model.ChatGroupCreateRequest;
import com.somirk.platform.core.message.model.ChatGroupMembersRequest;
import com.somirk.platform.core.message.model.ChatGroupMemberView;
import com.somirk.platform.core.message.model.ChatGroupMessageSendRequest;
import com.somirk.platform.core.message.model.ChatGroupMessageView;
import com.somirk.platform.core.message.model.ChatGroupView;
import com.somirk.platform.core.message.model.ChatMessageView;
import com.somirk.platform.core.message.model.ChatSendRequest;
import com.somirk.platform.core.message.model.ChatUserView;
import com.somirk.platform.core.message.model.PageRecordsView;
import com.somirk.platform.core.message.support.MessageTimeSupport;
import com.somirk.platform.core.message.websocket.MessageWebSocketRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ChatService {
    private final SysUserMapper userMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final ChatGroupMapper chatGroupMapper;
    private final ChatGroupMemberMapper chatGroupMemberMapper;
    private final ChatGroupMessageMapper chatGroupMessageMapper;
    private final MessageWebSocketRegistry webSocketRegistry;

    public ChatService(
            SysUserMapper userMapper,
            ChatMessageMapper chatMessageMapper,
            ChatGroupMapper chatGroupMapper,
            ChatGroupMemberMapper chatGroupMemberMapper,
            ChatGroupMessageMapper chatGroupMessageMapper,
            MessageWebSocketRegistry webSocketRegistry) {
        this.userMapper = userMapper;
        this.chatMessageMapper = chatMessageMapper;
        this.chatGroupMapper = chatGroupMapper;
        this.chatGroupMemberMapper = chatGroupMemberMapper;
        this.chatGroupMessageMapper = chatGroupMessageMapper;
        this.webSocketRegistry = webSocketRegistry;
    }

    public List<ChatUserView> users(UUID currentUserId) {
        var activeUsers = userMapper.selectListByQuery(QueryWrapper.create()
                .where("status = ?", "ACTIVE")
                .and("id <> ?", currentUserId));
        var summaries = loadPrivateMessageSummaries(currentUserId);
        return activeUsers.stream()
                .map(user -> toChatUserView(user, summaries.get(user.getId())))
                .sorted(Comparator.comparing((ChatUserView view) -> view.lastMessageTime() == null ? "" : view.lastMessageTime())
                        .reversed())
                .toList();
    }

    public PageRecordsView<ChatMessageView> history(UUID currentUserId, UUID targetId, int page, int pageSize) {
        requireUser(targetId);
        var query = QueryWrapper.create()
                .where("(sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?)",
                        currentUserId, targetId, targetId, currentUserId)
                .orderBy("send_time", true);
        Page<ChatMessage> result = chatMessageMapper.paginate(Page.of(page, pageSize), query);
        var userCache = new HashMap<UUID, SysUser>();
        var records = result.getRecords().stream()
                .map(message -> toChatMessageView(message, userCache))
                .toList();
        return new PageRecordsView<>(records, result.getTotalRow());
    }

    @Transactional
    public ChatMessageView send(UUID currentUserId, ChatSendRequest request) {
        if (request.receiverId() == null || request.receiverId().isBlank()) {
            throw new IllegalArgumentException("接收人不能为空");
        }
        if (request.content() == null || request.content().isBlank()) {
            throw new IllegalArgumentException("消息内容不能为空");
        }
        UUID receiverId = UUID.fromString(request.receiverId());
        requireUser(receiverId);

        var row = new ChatMessage();
        row.setId(UUID.randomUUID());
        row.setSenderId(currentUserId);
        row.setReceiverId(receiverId);
        row.setContent(request.content().trim());
        row.setMsgType(request.msgType() == null ? 1 : request.msgType());
        row.setSendTime(MessageTimeSupport.now());
        chatMessageMapper.insert(row);
        return toChatMessageView(row, new HashMap<>());
    }

    public List<ChatGroupView> groups(UUID currentUserId) {
        var memberRows = chatGroupMemberMapper.selectListByQuery(
                QueryWrapper.create().where("user_id = ?", currentUserId));
        if (memberRows.isEmpty()) {
            return List.of();
        }
        var groupIds = memberRows.stream().map(ChatGroupMember::getGroupId).toList();
        var groups = chatGroupMapper.selectListByQuery(
                QueryWrapper.create().where("id IN (" + placeholders(groupIds.size()) + ")", groupIds.toArray())
                        .orderBy("last_message_time", false));
        var ownerCache = new HashMap<UUID, SysUser>();
        var memberCounts = countMembers(groupIds);
        return groups.stream()
                .map(group -> toChatGroupView(group, ownerCache, memberCounts.getOrDefault(group.getId(), 0)))
                .toList();
    }

    @Transactional
    public ChatGroupView createGroup(UUID currentUserId, ChatGroupCreateRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("群名称不能为空");
        }
        Set<UUID> memberIds = new HashSet<>();
        memberIds.add(currentUserId);
        if (request.memberIds() != null) {
            for (String memberId : request.memberIds()) {
                if (memberId != null && !memberId.isBlank()) {
                    memberIds.add(UUID.fromString(memberId));
                }
            }
        }
        for (UUID memberId : memberIds) {
            requireUser(memberId);
        }

        var now = MessageTimeSupport.now();
        var group = new ChatGroup();
        group.setId(UUID.randomUUID());
        group.setName(request.name().trim());
        group.setOwnerId(currentUserId);
        group.setLastMessage("");
        group.setLastMessageTime(now);
        group.setCreatedAt(now);
        chatGroupMapper.insert(group);

        for (UUID memberId : memberIds) {
            var member = new ChatGroupMember();
            member.setGroupId(group.getId());
            member.setUserId(memberId);
            member.setRole(memberId.equals(currentUserId) ? 1 : 0);
            chatGroupMemberMapper.insert(member);
        }

        var owner = requireUser(currentUserId);
        return new ChatGroupView(
                group.getId().toString(),
                group.getName(),
                group.getOwnerId().toString(),
                owner.getDisplayName(),
                memberIds.size(),
                "",
                MessageTimeSupport.format(group.getLastMessageTime()));
    }

    public PageRecordsView<ChatGroupMessageView> groupMessages(UUID currentUserId, UUID groupId, int page, int pageSize) {
        requireGroupMember(currentUserId, groupId);
        var query = QueryWrapper.create()
                .where("group_id = ?", groupId)
                .orderBy("send_time", true);
        Page<ChatGroupMessage> result = chatGroupMessageMapper.paginate(Page.of(page, pageSize), query);
        var userCache = new HashMap<UUID, SysUser>();
        var records = result.getRecords().stream()
                .map(message -> toChatGroupMessageView(message, userCache))
                .toList();
        return new PageRecordsView<>(records, result.getTotalRow());
    }

    @Transactional
    public ChatGroupMessageView sendGroupMessage(UUID currentUserId, UUID groupId, ChatGroupMessageSendRequest request) {
        requireGroupMember(currentUserId, groupId);
        if (request.content() == null || request.content().isBlank()) {
            throw new IllegalArgumentException("消息内容不能为空");
        }

        var now = MessageTimeSupport.now();
        var row = new ChatGroupMessage();
        row.setId(UUID.randomUUID());
        row.setGroupId(groupId);
        row.setSenderId(currentUserId);
        row.setContent(request.content().trim());
        row.setMsgType(request.msgType() == null ? 1 : request.msgType());
        row.setSendTime(now);
        chatGroupMessageMapper.insert(row);

        var group = chatGroupMapper.selectOneById(groupId);
        if (group != null) {
            group.setLastMessage(row.getContent());
            group.setLastMessageTime(now);
            chatGroupMapper.update(group);
        }
        return toChatGroupMessageView(row, new HashMap<>());
    }

    public List<UUID> groupMemberIds(UUID groupId) {
        return chatGroupMemberMapper.selectListByQuery(QueryWrapper.create().where("group_id = ?", groupId))
                .stream()
                .map(ChatGroupMember::getUserId)
                .toList();
    }

    public List<ChatGroupMemberView> groupMembers(UUID currentUserId, UUID groupId) {
        var group = requireGroup(groupId);
        requireGroupMember(currentUserId, groupId);
        var members = chatGroupMemberMapper.selectListByQuery(QueryWrapper.create().where("group_id = ?", groupId));
        var userCache = new HashMap<UUID, SysUser>();
        return members.stream()
                .map(member -> toGroupMemberView(group, member, userCache))
                .toList();
    }

    @Transactional
    public void addGroupMembers(UUID currentUserId, UUID groupId, ChatGroupMembersRequest request) {
        var group = requireGroup(groupId);
        requireGroupAdmin(currentUserId, group);
        if (request.memberIds() == null || request.memberIds().isEmpty()) {
            throw new IllegalArgumentException("成员不能为空");
        }
        for (String memberId : request.memberIds()) {
            if (memberId == null || memberId.isBlank()) {
                continue;
            }
            UUID userId = UUID.fromString(memberId);
            requireUser(userId);
            var existing = chatGroupMemberMapper.selectOneByQuery(QueryWrapper.create()
                    .where("group_id = ?", groupId)
                    .and("user_id = ?", userId));
            if (existing != null) {
                continue;
            }
            var member = new ChatGroupMember();
            member.setGroupId(groupId);
            member.setUserId(userId);
            member.setRole(0);
            chatGroupMemberMapper.insert(member);
        }
    }

    @Transactional
    public void removeGroupMember(UUID currentUserId, UUID groupId, UUID targetUserId) {
        var group = requireGroup(groupId);
        if (targetUserId.equals(group.getOwnerId())) {
            throw new IllegalArgumentException("不能移除群主");
        }
        if (targetUserId.equals(currentUserId)) {
            chatGroupMemberMapper.deleteByQuery(QueryWrapper.create()
                    .where("group_id = ?", groupId)
                    .and("user_id = ?", currentUserId));
            return;
        }
        requireGroupAdmin(currentUserId, group);
        chatGroupMemberMapper.deleteByQuery(QueryWrapper.create()
                .where("group_id = ?", groupId)
                .and("user_id = ?", targetUserId));
    }

    @Transactional
    public void setGroupAdmin(UUID currentUserId, UUID groupId, UUID targetUserId, boolean admin) {
        var group = requireGroup(groupId);
        if (!currentUserId.equals(group.getOwnerId())) {
            throw new IllegalArgumentException("仅群主可设置管理员");
        }
        if (targetUserId.equals(group.getOwnerId())) {
            throw new IllegalArgumentException("群主无需设置管理员");
        }
        requireUser(targetUserId);
        var member = chatGroupMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where("group_id = ?", groupId)
                .and("user_id = ?", targetUserId));
        if (member == null) {
            throw new IllegalArgumentException("成员不存在");
        }
        member.setRole(admin ? 1 : 0);
        chatGroupMemberMapper.update(member);
    }

    private ChatGroup requireGroup(UUID groupId) {
        var group = chatGroupMapper.selectOneById(groupId);
        if (group == null) {
            throw new IllegalArgumentException("群聊不存在");
        }
        return group;
    }

    private void requireGroupAdmin(UUID currentUserId, ChatGroup group) {
        if (currentUserId.equals(group.getOwnerId())) {
            return;
        }
        var member = chatGroupMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where("group_id = ?", group.getId())
                .and("user_id = ?", currentUserId));
        if (member == null || member.getRole() < 1) {
            throw new IllegalArgumentException("无权操作该群聊");
        }
    }

    private ChatGroupMemberView toGroupMemberView(ChatGroup group, ChatGroupMember member, Map<UUID, SysUser> userCache) {
        var user = loadUser(member.getUserId(), userCache);
        boolean owner = group.getOwnerId().equals(member.getUserId());
        int role = owner ? 2 : member.getRole();
        return new ChatGroupMemberView(
                member.getUserId().toString(),
                user == null ? "" : user.getUsername(),
                user == null ? "" : user.getDisplayName(),
                user == null || user.getAvatar() == null ? "" : user.getAvatar(),
                role,
                owner);
    }

    private Map<UUID, PrivateSummary> loadPrivateMessageSummaries(UUID currentUserId) {
        var messages = chatMessageMapper.selectListByQuery(QueryWrapper.create()
                .where("sender_id = ? OR receiver_id = ?", currentUserId, currentUserId)
                .orderBy("send_time", false));
        var summaries = new HashMap<UUID, PrivateSummary>();
        for (var message : messages) {
            UUID peerId = message.getSenderId().equals(currentUserId)
                    ? message.getReceiverId()
                    : message.getSenderId();
            summaries.putIfAbsent(peerId, new PrivateSummary(message.getContent(), message.getSendTime()));
        }
        return summaries;
    }

    private Map<UUID, Integer> countMembers(List<UUID> groupIds) {
        var counts = new HashMap<UUID, Integer>();
        for (UUID groupId : groupIds) {
            int count = (int) chatGroupMemberMapper.selectCountByQuery(
                    QueryWrapper.create().where("group_id = ?", groupId));
            counts.put(groupId, count);
        }
        return counts;
    }

    private ChatUserView toChatUserView(SysUser user, PrivateSummary summary) {
        return new ChatUserView(
                user.getId().toString(),
                user.getUsername(),
                user.getDisplayName(),
                user.getAvatar() == null ? "" : user.getAvatar(),
                summary == null ? null : summary.content(),
                summary == null ? null : MessageTimeSupport.format(summary.time()),
                false,
                webSocketRegistry.isOnline(user.getId()));
    }

    private ChatMessageView toChatMessageView(ChatMessage message, Map<UUID, SysUser> userCache) {
        var sender = loadUser(message.getSenderId(), userCache);
        return new ChatMessageView(
                message.getId().toString(),
                message.getSenderId().toString(),
                sender == null ? "" : sender.getDisplayName(),
                sender == null || sender.getAvatar() == null ? "" : sender.getAvatar(),
                message.getReceiverId().toString(),
                message.getContent(),
                message.getMsgType(),
                MessageTimeSupport.format(message.getSendTime()));
    }

    private ChatGroupView toChatGroupView(ChatGroup group, Map<UUID, SysUser> ownerCache, int memberCount) {
        var owner = loadUser(group.getOwnerId(), ownerCache);
        return new ChatGroupView(
                group.getId().toString(),
                group.getName(),
                group.getOwnerId().toString(),
                owner == null ? "" : owner.getDisplayName(),
                memberCount,
                group.getLastMessage() == null ? "" : group.getLastMessage(),
                MessageTimeSupport.format(group.getLastMessageTime()));
    }

    private ChatGroupMessageView toChatGroupMessageView(ChatGroupMessage message, Map<UUID, SysUser> userCache) {
        var sender = loadUser(message.getSenderId(), userCache);
        return new ChatGroupMessageView(
                message.getId().toString(),
                message.getGroupId().toString(),
                message.getSenderId().toString(),
                sender == null ? "" : sender.getDisplayName(),
                sender == null || sender.getAvatar() == null ? "" : sender.getAvatar(),
                message.getContent(),
                message.getMsgType(),
                MessageTimeSupport.format(message.getSendTime()));
    }

    private SysUser loadUser(UUID userId, Map<UUID, SysUser> cache) {
        return cache.computeIfAbsent(userId, id -> userMapper.selectOneById(id));
    }

    private SysUser requireUser(UUID userId) {
        var user = userMapper.selectOneById(userId);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            throw new IllegalArgumentException("用户不存在");
        }
        return user;
    }

    private void requireGroupMember(UUID currentUserId, UUID groupId) {
        requireGroup(groupId);
        var member = chatGroupMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where("group_id = ?", groupId)
                .and("user_id = ?", currentUserId));
        if (member == null) {
            throw new IllegalArgumentException("无权访问该群聊");
        }
    }

    private static String placeholders(int size) {
        return String.join(", ", java.util.Collections.nCopies(size, "?"));
    }

    private record PrivateSummary(String content, java.time.Instant time) {
    }
}
