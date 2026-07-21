package com.somirk.platform.core.message.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.message.entity.SysNotice;
import com.somirk.platform.core.message.entity.SysNoticeSendLog;
import com.somirk.platform.core.message.entity.SysNoticeUser;
import com.somirk.platform.core.message.mapper.SysNoticeMapper;
import com.somirk.platform.core.message.mapper.SysNoticeSendLogMapper;
import com.somirk.platform.core.message.mapper.SysNoticeUserMapper;
import com.somirk.platform.core.message.model.NoticeChannelOptionView;
import com.somirk.platform.core.message.model.NoticeInboxView;
import com.somirk.platform.core.message.model.NoticeSaveRequest;
import com.somirk.platform.core.message.model.NoticeSendLogView;
import com.somirk.platform.core.message.model.PageRecordsView;
import com.somirk.platform.core.message.model.SysNoticeView;
import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import com.somirk.platform.core.integration.email.EmailDispatchService;
import com.somirk.platform.core.integration.push.PushWebhookService;
import com.somirk.platform.core.message.websocket.MessagePushService;
import com.somirk.platform.core.message.support.MessageTimeSupport;
import com.somirk.platform.core.message.support.NoticeChannelSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class NoticeService {
    private final SysNoticeMapper noticeMapper;
    private final SysNoticeSendLogMapper sendLogMapper;
    private final SysNoticeUserMapper noticeUserMapper;
    private final SysUserMapper userMapper;
    private final NoticeChannelSupport channelSupport;
    private final PushWebhookService pushWebhookService;
    private final EmailDispatchService emailDispatchService;
    private final ConfigJsonReader configReader;
    private final MessagePushService pushService;

    public NoticeService(
            SysNoticeMapper noticeMapper,
            SysNoticeSendLogMapper sendLogMapper,
            SysNoticeUserMapper noticeUserMapper,
            SysUserMapper userMapper,
            NoticeChannelSupport channelSupport,
            PushWebhookService pushWebhookService,
            EmailDispatchService emailDispatchService,
            ConfigJsonReader configReader,
            MessagePushService pushService) {
        this.noticeMapper = noticeMapper;
        this.sendLogMapper = sendLogMapper;
        this.noticeUserMapper = noticeUserMapper;
        this.userMapper = userMapper;
        this.channelSupport = channelSupport;
        this.pushWebhookService = pushWebhookService;
        this.emailDispatchService = emailDispatchService;
        this.configReader = configReader;
        this.pushService = pushService;
    }

    public PageRecordsView<SysNoticeView> page(int page, int pageSize, String title, Integer noticeType, Integer status) {
        var query = QueryWrapper.create().orderBy("created_at", false);
        if (title != null && !title.isBlank()) {
            query.and("title LIKE ?", "%" + title.trim() + "%");
        }
        if (noticeType != null) {
            query.and("notice_type = ?", noticeType);
        }
        if (status != null) {
            query.and("status = ?", status);
        }
        Page<SysNotice> result = noticeMapper.paginate(Page.of(page, pageSize), query);
        var records = result.getRecords().stream().map(this::toView).toList();
        return new PageRecordsView<>(records, result.getTotalRow());
    }

    public SysNoticeView detail(UUID id) {
        return toView(requireNotice(id));
    }

    @Transactional
    public void create(NoticeSaveRequest request, String createName) {
        var row = new SysNotice();
        row.setId(UUID.randomUUID());
        applyRequest(row, request);
        row.setCreateName(createName);
        row.setCreatedAt(MessageTimeSupport.now());
        noticeMapper.insert(row);
        if (row.getStatus() == 1) {
            createSendLogs(row, channelSupport.readJsonArray(row.getChannels()));
        }
    }

    @Transactional
    public void update(UUID id, NoticeSaveRequest request) {
        var row = requireNotice(id);
        applyRequest(row, request);
        noticeMapper.update(row);
    }

    @Transactional
    public void remove(UUID id) {
        sendLogMapper.deleteByQuery(QueryWrapper.create().where("notice_id = ?", id));
        noticeMapper.deleteById(id);
    }

    @Transactional
    public void publish(UUID id) {
        var row = requireNotice(id);
        row.setStatus(1);
        noticeMapper.update(row);
        createSendLogs(row, channelSupport.readJsonArray(row.getChannels()));
    }

    @Transactional
    public void resend(UUID id) {
        var row = requireNotice(id);
        if (row.getStatus() != 1) {
            throw new IllegalArgumentException("仅已发布通知可再次推送");
        }
        createSendLogs(row, channelSupport.readJsonArray(row.getChannels()));
    }

    public List<NoticeChannelOptionView> channels() {
        return channelSupport.channelOptions();
    }

    public PageRecordsView<NoticeInboxView> myInbox(UUID userId, int page, int pageSize) {
        var query = QueryWrapper.create()
                .where("user_id = ?", userId)
                .orderBy("created_at", false);
        Page<SysNoticeUser> result = noticeUserMapper.paginate(Page.of(page, pageSize), query);
        var records = result.getRecords().stream()
                .map(row -> toInboxView(row, requireNotice(row.getNoticeId())))
                .toList();
        return new PageRecordsView<>(records, result.getTotalRow());
    }

    @Transactional
    public void markRead(UUID userId, UUID inboxId) {
        var row = noticeUserMapper.selectOneByQuery(QueryWrapper.create()
                .where("id = ?", inboxId)
                .and("user_id = ?", userId));
        if (row == null) {
            throw new IllegalArgumentException("通知不存在");
        }
        if (row.getIsRead() == 0) {
            row.setIsRead(1);
            row.setReadTime(MessageTimeSupport.now());
            noticeUserMapper.update(row);
            pushService.pushUnread(userId, unreadCount(userId));
        }
    }

    public long unreadCount(UUID userId) {
        return noticeUserMapper.selectCountByQuery(QueryWrapper.create()
                .where("user_id = ?", userId)
                .and("is_read = ?", 0));
    }

    public List<NoticeSendLogView> sendLogs(UUID noticeId) {
        requireNotice(noticeId);
        var rows = sendLogMapper.selectListByQuery(
                QueryWrapper.create().where("notice_id = ?", noticeId).orderBy("send_time", false));
        return rows.stream().map(this::toSendLogView).toList();
    }

    @Transactional
    public void retry(UUID noticeId, String channel) {
        requireNotice(noticeId);
        if (channel == null || channel.isBlank()) {
            throw new IllegalArgumentException("渠道不能为空");
        }
        var log = sendLogMapper.selectOneByQuery(QueryWrapper.create()
                .where("notice_id = ?", noticeId)
                .and("channel = ?", channel));
        if (log == null) {
            return;
        }
        var notice = requireNotice(noticeId);
        boolean enabled = channelSupport.isChannelEnabled(channel);
        var dispatch = dispatchChannel(notice, channel, enabled, log.getTargetCount(), resolveTargetUserIds(notice));
        log.setStatus(dispatch.status());
        log.setSuccessCount(dispatch.successCount());
        log.setErrorMsg(dispatch.errorMsg());
        log.setSendTime(MessageTimeSupport.now());
        sendLogMapper.update(log);
    }

    private void applyRequest(SysNotice row, NoticeSaveRequest request) {
        row.setTitle(request.title() == null ? "" : request.title());
        row.setContent(request.content() == null ? "" : request.content());
        row.setNoticeType(request.noticeType() == null ? 1 : request.noticeType());
        var channels = channelSupport.defaultChannels(request.channels());
        row.setChannels(channelSupport.writeJsonArray(channels));
        row.setTargetType(request.targetType() == null ? 3 : request.targetType());
        row.setTargetIds(channelSupport.writeJsonArray(request.targetIds()));
        row.setStatus(request.status() == null ? 0 : request.status());
    }

    private void createSendLogs(SysNotice notice, List<String> channels) {
        if (channels == null || channels.isEmpty()) {
            channels = List.of("station");
        }
        List<UUID> targetUserIds = resolveTargetUserIds(notice);
        int targetCount = targetUserIds.size();
        var now = MessageTimeSupport.now();
        for (String channel : channels) {
            boolean enabled = channelSupport.isChannelEnabled(channel);
            var dispatch = dispatchChannel(notice, channel, enabled, targetCount, targetUserIds);
            var log = new SysNoticeSendLog();
            log.setId(UUID.randomUUID());
            log.setNoticeId(notice.getId());
            log.setChannel(channel);
            log.setStatus(dispatch.status());
            log.setTargetCount(targetCount);
            log.setSuccessCount(dispatch.successCount());
            log.setErrorMsg(dispatch.errorMsg());
            log.setSendTime(now);
            sendLogMapper.insert(log);
        }
    }

    private ChannelDispatchResult dispatchChannel(
            SysNotice notice, String channel, boolean enabled, int targetCount, List<UUID> targetUserIds) {
        if (!enabled) {
            return new ChannelDispatchResult(2, 0, "渠道未配置");
        }
        if ("station".equals(channel)) {
            deliverStation(notice, targetUserIds);
            return new ChannelDispatchResult(1, targetCount, "");
        }
        try {
            if ("email".equals(channel)) {
                int success = sendEmailToUsers(notice, targetUserIds);
                if (success == 0) {
                    return new ChannelDispatchResult(2, 0, "目标用户无可用邮箱或邮件发送失败");
                }
                return new ChannelDispatchResult(success == targetCount ? 1 : 2, success, success < targetCount ? "部分用户发送失败" : "");
            }
            if ("dingtalk".equals(channel) || "feishu".equals(channel) || "wechat_work".equals(channel)) {
                pushWebhookService.send(channel, notice.getTitle(), notice.getContent());
                return new ChannelDispatchResult(1, targetCount, "");
            }
            return new ChannelDispatchResult(2, 0, "不支持的推送渠道");
        } catch (Exception e) {
            return new ChannelDispatchResult(2, 0, e.getMessage() == null ? "发送失败" : e.getMessage());
        }
    }

    private int sendEmailToUsers(SysNotice notice, List<UUID> targetUserIds) {
        int success = 0;
        for (UUID userId : targetUserIds) {
            SysUser user = userMapper.selectOneById(userId);
            if (user == null || user.getEmail() == null || user.getEmail().isBlank()) {
                continue;
            }
            try {
                emailDispatchService.send(user.getEmail(), notice.getTitle(), notice.getContent());
                success++;
            } catch (Exception ignored) {
                // continue other users
            }
        }
        return success;
    }

    private String emailRecipient() {
        var emailConfig = configReader.read("email");
        if (emailConfig == null) {
            return "";
        }
        String username = emailConfig.path("username").asString("");
        return username == null ? "" : username.trim();
    }

    private record ChannelDispatchResult(int status, int successCount, String errorMsg) {
    }

    private void deliverStation(SysNotice notice, List<UUID> targetUserIds) {
        var now = MessageTimeSupport.now();
        for (UUID userId : targetUserIds) {
            var existing = noticeUserMapper.selectOneByQuery(QueryWrapper.create()
                    .where("notice_id = ?", notice.getId())
                    .and("user_id = ?", userId));
            if (existing != null) {
                continue;
            }
            var row = new SysNoticeUser();
            row.setId(UUID.randomUUID());
            row.setNoticeId(notice.getId());
            row.setUserId(userId);
            row.setIsRead(0);
            row.setCreatedAt(now);
            noticeUserMapper.insert(row);
            var inboxView = toInboxView(row, notice);
            pushService.pushNotice(userId, inboxView);
            pushService.pushUnread(userId, unreadCount(userId));
        }
    }

    private List<UUID> resolveTargetUserIds(SysNotice notice) {
        Integer targetType = notice.getTargetType();
        if (targetType != null && targetType == 1) {
            var ids = channelSupport.readJsonArray(notice.getTargetIds());
            if (ids.isEmpty()) {
                return List.of();
            }
            var users = new ArrayList<UUID>();
            for (String id : ids) {
                if (id == null || id.isBlank()) {
                    continue;
                }
                try {
                    users.add(UUID.fromString(id));
                } catch (IllegalArgumentException ignored) {
                    // skip invalid id
                }
            }
            return users;
        }
        return userMapper.selectListByQuery(QueryWrapper.create().where("status = ?", "ACTIVE"))
                .stream()
                .map(user -> user.getId())
                .toList();
    }

    private NoticeInboxView toInboxView(SysNoticeUser row, SysNotice notice) {
        return new NoticeInboxView(
                row.getId().toString(),
                notice.getId().toString(),
                notice.getTitle(),
                notice.getContent(),
                notice.getNoticeType(),
                row.getIsRead(),
                MessageTimeSupport.format(notice.getCreatedAt()),
                MessageTimeSupport.format(row.getReadTime()));
    }

    private SysNotice requireNotice(UUID id) {
        var row = noticeMapper.selectOneById(id);
        if (row == null) {
            throw new IllegalArgumentException("通知不存在");
        }
        return row;
    }

    private SysNoticeView toView(SysNotice row) {
        return new SysNoticeView(
                row.getId().toString(),
                row.getTitle(),
                row.getContent(),
                row.getNoticeType(),
                channelSupport.readJsonArray(row.getChannels()),
                row.getTargetType(),
                channelSupport.readJsonArray(row.getTargetIds()),
                row.getStatus(),
                row.getCreateName(),
                MessageTimeSupport.format(row.getCreatedAt()));
    }

    private NoticeSendLogView toSendLogView(SysNoticeSendLog row) {
        return new NoticeSendLogView(
                row.getId().toString(),
                row.getNoticeId().toString(),
                row.getChannel(),
                row.getStatus(),
                row.getTargetCount(),
                row.getSuccessCount(),
                row.getErrorMsg() == null ? "" : row.getErrorMsg(),
                MessageTimeSupport.format(row.getSendTime()));
    }
}
