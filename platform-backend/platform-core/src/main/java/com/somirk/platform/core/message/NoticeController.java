package com.somirk.platform.core.message;

import com.somirk.platform.core.identity.service.IdentityService;
import com.somirk.platform.core.message.model.NoticeChannelOptionView;
import com.somirk.platform.core.message.model.NoticeInboxView;
import com.somirk.platform.core.message.model.NoticeSaveRequest;
import com.somirk.platform.core.message.model.NoticeSendLogView;
import com.somirk.platform.shared.api.PageResult;
import com.somirk.platform.core.message.model.SysNoticeView;
import com.somirk.platform.core.message.service.NoticeService;
import com.somirk.platform.core.session.SessionSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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
    PageResult<NoticeInboxView> myInbox(
            Authentication authentication,
            HttpServletRequest request,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return noticeService.myInbox(userId, page, pageSize);
    }

    @GetMapping("/my/unread-count")
    Long unreadCount(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return noticeService.unreadCount(userId);
    }

    @PostMapping("/my/{inboxId}/read")
    void markRead(
            @PathVariable UUID inboxId,
            Authentication authentication,
            HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        noticeService.markRead(userId, inboxId);
        
    }

    @GetMapping("/page")
    @PreAuthorize("@permission.check('message:notice:list')")
    PageResult<SysNoticeView> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Integer noticeType,
            @RequestParam(required = false) Integer status) {
        return noticeService.page(page, pageSize, title, noticeType, status);
    }

    @GetMapping("/channels")
    @PreAuthorize("@permission.check('message:notice:list')")
    List<NoticeChannelOptionView> channels() {
        return noticeService.channels();
    }

    @GetMapping("/{id}/send-logs")
    @PreAuthorize("@permission.check('message:notice:list')")
    List<NoticeSendLogView> sendLogs(@PathVariable UUID id) {
        return noticeService.sendLogs(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@permission.check('message:notice:list')")
    SysNoticeView detail(@PathVariable UUID id) {
        return noticeService.detail(id);
    }

    @PostMapping
    @PreAuthorize("@permission.check('message:notice:add')")
    void create(
            Authentication authentication,
            HttpServletRequest request,
            @Valid @RequestBody NoticeSaveRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        var profile = identityService.requireUserProfile(userId);
        noticeService.create(body, profile.username());
        
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('message:notice:edit')")
    void update(@PathVariable UUID id, @Valid @RequestBody NoticeSaveRequest body) {
        noticeService.update(id, body);
        
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('message:notice:delete')")
    void remove(@PathVariable UUID id) {
        noticeService.remove(id);
        
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("@permission.check('message:notice:edit')")
    void publish(@PathVariable UUID id) {
        noticeService.publish(id);
        
    }

    @PostMapping("/{id}/resend")
    @PreAuthorize("@permission.check('message:notice:edit')")
    void resend(@PathVariable UUID id) {
        noticeService.resend(id);
        
    }

    @PostMapping("/{id}/retry")
    @PreAuthorize("@permission.check('message:notice:edit')")
    void retry(@PathVariable UUID id, @RequestParam String channel) {
        noticeService.retry(id, channel);
        
    }
}
