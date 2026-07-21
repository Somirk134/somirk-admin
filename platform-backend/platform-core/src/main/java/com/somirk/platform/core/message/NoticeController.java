package com.somirk.platform.core.message;

import com.somirk.platform.core.identity.service.IdentityService;
import com.somirk.platform.core.message.model.NoticeChannelOptionView;
import com.somirk.platform.core.message.model.NoticeInboxView;
import com.somirk.platform.core.message.model.NoticeSaveRequest;
import com.somirk.platform.core.message.model.NoticeSendLogView;
import com.somirk.platform.core.message.model.PageRecordsView;
import com.somirk.platform.core.message.model.SysNoticeView;
import com.somirk.platform.core.message.service.NoticeService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notices")
public class NoticeController {
    private final NoticeService noticeService;
    private final IdentityService identityService;

    public NoticeController(NoticeService noticeService, IdentityService identityService) {
        this.noticeService = noticeService;
        this.identityService = identityService;
    }

    @GetMapping("/my")
    ApiResponse<PageRecordsView<NoticeInboxView>> myInbox(
            Authentication authentication,
            HttpServletRequest request,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(noticeService.myInbox(userId, page, pageSize), TraceId.current());
    }

    @GetMapping("/my/unread-count")
    ApiResponse<Long> unreadCount(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(noticeService.unreadCount(userId), TraceId.current());
    }

    @PostMapping("/my/{inboxId}/read")
    ApiResponse<Void> markRead(
            @PathVariable UUID inboxId,
            Authentication authentication,
            HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        noticeService.markRead(userId, inboxId);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/page")
    @PreAuthorize("@permission.check('message:notice:list')")
    ApiResponse<PageRecordsView<SysNoticeView>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Integer noticeType,
            @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(noticeService.page(page, pageSize, title, noticeType, status), TraceId.current());
    }

    @GetMapping("/channels")
    @PreAuthorize("@permission.check('message:notice:list')")
    ApiResponse<List<NoticeChannelOptionView>> channels() {
        return ApiResponse.ok(noticeService.channels(), TraceId.current());
    }

    @GetMapping("/{id}/send-logs")
    @PreAuthorize("@permission.check('message:notice:list')")
    ApiResponse<List<NoticeSendLogView>> sendLogs(@PathVariable UUID id) {
        return ApiResponse.ok(noticeService.sendLogs(id), TraceId.current());
    }

    @GetMapping("/{id}")
    @PreAuthorize("@permission.check('message:notice:list')")
    ApiResponse<SysNoticeView> detail(@PathVariable UUID id) {
        return ApiResponse.ok(noticeService.detail(id), TraceId.current());
    }

    @PostMapping
    @PreAuthorize("@permission.check('message:notice:add')")
    ApiResponse<Void> create(
            Authentication authentication,
            HttpServletRequest request,
            @RequestBody NoticeSaveRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        var profile = identityService.requireUserProfile(userId);
        noticeService.create(body, profile.username());
        return ApiResponse.ok(null, TraceId.current());
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('message:notice:edit')")
    ApiResponse<Void> update(@PathVariable UUID id, @RequestBody NoticeSaveRequest body) {
        noticeService.update(id, body);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('message:notice:delete')")
    ApiResponse<Void> remove(@PathVariable UUID id) {
        noticeService.remove(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("@permission.check('message:notice:edit')")
    ApiResponse<Void> publish(@PathVariable UUID id) {
        noticeService.publish(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/{id}/resend")
    @PreAuthorize("@permission.check('message:notice:edit')")
    ApiResponse<Void> resend(@PathVariable UUID id) {
        noticeService.resend(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/{id}/retry")
    @PreAuthorize("@permission.check('message:notice:edit')")
    ApiResponse<Void> retry(@PathVariable UUID id, @RequestParam String channel) {
        noticeService.retry(id, channel);
        return ApiResponse.ok(null, TraceId.current());
    }
}
