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
import com.somirk.platform.core.message.model.PageRecordsView;
import com.somirk.platform.core.message.service.ChatService;
import com.somirk.platform.core.session.SessionSupport;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.http.HttpServletRequest;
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
    ApiResponse<List<ChatUserView>> users(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(chatService.users(userId), TraceId.current());
    }

    @GetMapping("/history/{targetId}")
    @PreAuthorize("@permission.check('message:chat:view')")
    ApiResponse<PageRecordsView<ChatMessageView>> history(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID targetId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(chatService.history(userId, targetId, page, pageSize), TraceId.current());
    }

    @PostMapping("/send")
    @PreAuthorize("@permission.check('message:chat:view')")
    ApiResponse<ChatMessageView> send(
            Authentication authentication,
            HttpServletRequest request,
            @RequestBody ChatSendRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(chatService.send(userId, body), TraceId.current());
    }

    @GetMapping("/groups")
    @PreAuthorize("@permission.check('message:chat:view')")
    ApiResponse<List<ChatGroupView>> groups(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(chatService.groups(userId), TraceId.current());
    }

    @PostMapping("/groups")
    @PreAuthorize("@permission.check('message:chat:view')")
    ApiResponse<ChatGroupView> createGroup(
            Authentication authentication,
            HttpServletRequest request,
            @RequestBody ChatGroupCreateRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(chatService.createGroup(userId, body), TraceId.current());
    }

    @GetMapping("/groups/{groupId}/messages")
    @PreAuthorize("@permission.check('message:chat:view')")
    ApiResponse<PageRecordsView<ChatGroupMessageView>> groupMessages(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(chatService.groupMessages(userId, groupId, page, pageSize), TraceId.current());
    }

    @PostMapping("/groups/{groupId}/message")
    @PreAuthorize("@permission.check('message:chat:view')")
    ApiResponse<ChatGroupMessageView> sendGroupMessage(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId,
            @RequestBody ChatGroupMessageSendRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(chatService.sendGroupMessage(userId, groupId, body), TraceId.current());
    }

    @GetMapping("/groups/{groupId}/members")
    @PreAuthorize("@permission.check('message:chat:view')")
    ApiResponse<List<ChatGroupMemberView>> groupMembers(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(chatService.groupMembers(userId, groupId), TraceId.current());
    }

    @PostMapping("/groups/{groupId}/members")
    @PreAuthorize("@permission.check('message:chat:view')")
    ApiResponse<Void> addGroupMembers(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId,
            @RequestBody ChatGroupMembersRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        chatService.addGroupMembers(userId, groupId, body);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/groups/{groupId}/members/{targetUserId}")
    @PreAuthorize("@permission.check('message:chat:view')")
    ApiResponse<Void> removeGroupMember(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId,
            @PathVariable UUID targetUserId) {
        var userId = SessionSupport.requireUserId(request, authentication);
        chatService.removeGroupMember(userId, groupId, targetUserId);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/groups/{groupId}/members/{targetUserId}/admin")
    @PreAuthorize("@permission.check('message:chat:view')")
    ApiResponse<Void> setGroupAdmin(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable UUID groupId,
            @PathVariable UUID targetUserId,
            @RequestParam(defaultValue = "true") boolean admin) {
        var userId = SessionSupport.requireUserId(request, authentication);
        chatService.setGroupAdmin(userId, groupId, targetUserId, admin);
        return ApiResponse.ok(null, TraceId.current());
    }
}
