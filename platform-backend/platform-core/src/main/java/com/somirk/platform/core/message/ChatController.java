package com.somirk.platform.core.message;

import com.somirk.platform.core.message.model.ChatGroupCreateRequest;
import com.somirk.platform.core.message.model.ChatGroupMembersRequest;
import com.somirk.platform.core.message.model.ChatGroupMemberView;
import com.somirk.platform.core.message.model.ChatGroupMessageSendRequest;
import com.somirk.platform.core.message.model.ChatGroupMessageView;
import com.somirk.platform.core.message.model.ChatGroupView;
import com.somirk.platform.core.message.model.ChatMessageView;
import com.somirk.platform.core.message.model.ChatSendRequest;
import com.somirk.platform.core.message.model.ChatUserView;
import com.somirk.platform.shared.api.PageResult;
import com.somirk.platform.core.message.service.ChatService;
import com.somirk.platform.core.session.SessionSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {
    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/users")
    @PreAuthorize("@permission.check('message:chat:view')")
    List<ChatUserView> users(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return chatService.users(userId);
    }

    @GetMapping("/history/{targetId}")
    @PreAuthorize("@permission.check('message:chat:view')")
    PageResult<ChatMessageView> history(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID targetId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return chatService.history(userId, targetId, page, pageSize);
    }

    @PostMapping("/send")
    @PreAuthorize("@permission.check('message:chat:view')")
    ChatMessageView send(
            Authentication authentication,
            HttpServletRequest request,
            @Valid @RequestBody ChatSendRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return chatService.send(userId, body);
    }

    @GetMapping("/groups")
    @PreAuthorize("@permission.check('message:chat:view')")
    List<ChatGroupView> groups(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return chatService.groups(userId);
    }

    @PostMapping("/groups")
    @PreAuthorize("@permission.check('message:chat:view')")
    ChatGroupView createGroup(
            Authentication authentication,
            HttpServletRequest request,
            @Valid @RequestBody ChatGroupCreateRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return chatService.createGroup(userId, body);
    }

    @GetMapping("/groups/{groupId}/messages")
    @PreAuthorize("@permission.check('message:chat:view')")
    PageResult<ChatGroupMessageView> groupMessages(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return chatService.groupMessages(userId, groupId, page, pageSize);
    }

    @PostMapping("/groups/{groupId}/message")
    @PreAuthorize("@permission.check('message:chat:view')")
    ChatGroupMessageView sendGroupMessage(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId,
            @Valid @RequestBody ChatGroupMessageSendRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return chatService.sendGroupMessage(userId, groupId, body);
    }

    @GetMapping("/groups/{groupId}/members")
    @PreAuthorize("@permission.check('message:chat:view')")
    List<ChatGroupMemberView> groupMembers(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return chatService.groupMembers(userId, groupId);
    }

    @PostMapping("/groups/{groupId}/members")
    @PreAuthorize("@permission.check('message:chat:view')")
    void addGroupMembers(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId,
            @Valid @RequestBody ChatGroupMembersRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        chatService.addGroupMembers(userId, groupId, body);
        
    }

    @DeleteMapping("/groups/{groupId}/members/{targetUserId}")
    @PreAuthorize("@permission.check('message:chat:view')")
    void removeGroupMember(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId,
            @PathVariable UUID targetUserId) {
        var userId = SessionSupport.requireUserId(request, authentication);
        chatService.removeGroupMember(userId, groupId, targetUserId);
        
    }

    @PostMapping("/groups/{groupId}/members/{targetUserId}/admin")
    @PreAuthorize("@permission.check('message:chat:view')")
    void setGroupAdmin(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId,
            @PathVariable UUID targetUserId,
            @RequestParam(defaultValue = "true") boolean admin) {
        var userId = SessionSupport.requireUserId(request, authentication);
        chatService.setGroupAdmin(userId, groupId, targetUserId, admin);
        
    }
}
