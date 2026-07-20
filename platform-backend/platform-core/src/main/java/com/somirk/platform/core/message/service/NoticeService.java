package com.somirk.platform.core.message.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.message.entity.SysNotice;
import com.somirk.platform.core.message.entity.SysNoticeSendLog;
import com.somirk.platform.core.message.mapper.SysNoticeMapper;
import com.somirk.platform.core.message.mapper.SysNoticeSendLogMapper;
import com.somirk.platform.core.message.model.NoticeChannelOptionView;
import com.somirk.platform.core.message.model.NoticeSaveRequest;
import com.somirk.platform.core.message.model.NoticeSendLogView;
import com.somirk.platform.core.message.model.PageRecordsView;
import com.somirk.platform.core.message.model.SysNoticeView;
import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import com.somirk.platform.core.integration.email.EmailDispatchService;
import com.somirk.platform.core.integration.push.PushWebhookService;
import com.somirk.platform.core.message.support.MessageTimeSupport;
import com.somirk.platform.core.message.support.NoticeChannelSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NoticeService {
    private final SysNoticeMapper noticeMapper;
    private final SysNoticeSendLogMapper sendLogMapper;
    private final SysUserMapper userMapper;
    private final NoticeChannelSupport channelSupport;
    private final PushWebhookService pushWebhookService;
    private final EmailDispatchService emailDispatchService;
    private final ConfigJsonReader configReader;

    public NoticeService(
            SysNoticeMapper noticeMapper,
            SysNoticeSendLogMapper sendLogMapper,
            SysUserMapper userMapper,
            NoticeChannelSupport channelSupport,
            PushWebhookService pushWebhookService,
            EmailDispatchService emailDispatchService,
            ConfigJsonReader configReader) {
        this.noticeMapper = noticeMapper;
        this.sendLogMapper = sendLogMapper;
        this.userMapper = userMapper;
        this.channelSupport = channelSupport;
        this.pushWebhookService = pushWebhookService;
        this.emailDispatchService = emailDispatchService;
        this.configReader = configReader;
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
        var dispatch = dispatchChannel(notice, channel, enabled, log.getTargetCount());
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
        int targetCount = countActiveUsers();
        var now = MessageTimeSupport.now();
        for (String channel : channels) {
            boolean enabled = channelSupport.isChannelEnabled(channel);
            var dispatch = dispatchChannel(notice, channel, enabled, targetCount);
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
            SysNotice notice, String channel, boolean enabled, int targetCount) {
        if (!enabled) {
            return new ChannelDispatchResult(2, 0, "渠道未配置");
        }
        if ("station".equals(channel)) {
            return new ChannelDispatchResult(1, targetCount, "");
        }
        try {
            if ("email".equals(channel)) {
                String recipient = emailRecipient();
                if (recipient.isBlank()) {
                    return new ChannelDispatchResult(2, 0, "未配置可用的邮件收件地址");
                }
                emailDispatchService.send(recipient, notice.getTitle(), notice.getContent());
                return new ChannelDispatchResult(1, targetCount, "");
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

    private int countActiveUsers() {
        return (int) userMapper.selectCountByQuery(QueryWrapper.create().where("status = ?", "ACTIVE"));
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
