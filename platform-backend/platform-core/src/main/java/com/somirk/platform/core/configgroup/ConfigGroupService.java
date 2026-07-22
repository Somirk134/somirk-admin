package com.somirk.platform.core.configgroup;

import com.somirk.platform.shared.api.ApiExceptions;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.configgroup.entity.SysConfigGroup;
import com.somirk.platform.core.configgroup.entity.SysSmsLog;
import com.somirk.platform.core.configgroup.mapper.SysConfigGroupMapper;
import com.somirk.platform.core.configgroup.mapper.SysSmsLogMapper;
import com.somirk.platform.core.configgroup.runtime.ConfigCacheService;
import com.somirk.platform.core.integration.email.EmailDispatchService;
import com.somirk.platform.core.integration.payment.PaymentDispatchService;
import com.somirk.platform.core.integration.sms.SmsDispatchService;
import com.somirk.platform.core.security.crypto.ApiCryptoService;
import com.somirk.platform.core.security.satoken.SaTokenDynamicConfigurer;
import com.somirk.platform.core.configgroup.model.ConfigGroupDetailView;
import com.somirk.platform.core.configgroup.model.ConfigGroupMetaView;
import com.somirk.platform.core.configgroup.model.KeyPairView;
import com.somirk.platform.core.configgroup.model.PaymentTestView;
import com.somirk.platform.core.configgroup.model.SmsLogView;
import com.somirk.platform.core.system.entity.SysConfig;
import com.somirk.platform.core.system.mapper.SysConfigMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.KeyPairGenerator;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ConfigGroupService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 与前端 mock 页签顺序一致 */
    private static final List<String> MOCK_ORDER = List.of(
            "system", "register", "login", "password", "email", "emailTemplate", "sms",
            "storage", "push", "thirdParty", "payment", "security");
    private static final Map<String, Integer> ORDER_INDEX = buildOrderIndex(MOCK_ORDER);

    private static Map<String, Integer> buildOrderIndex(List<String> order) {
        var map = new HashMap<String, Integer>();
        for (int i = 0; i < order.size(); i++) {
            map.put(order.get(i), i);
        }
        return map;
    }

    private final SysConfigGroupMapper configGroupMapper;
    private final SysSmsLogMapper smsLogMapper;
    private final SysConfigMapper configMapper;
    private final ObjectMapper objectMapper;
    private final ConfigCacheService configCacheService;
    private final EmailDispatchService emailDispatchService;
    private final SmsDispatchService smsDispatchService;
    private final PaymentDispatchService paymentDispatchService;
    private final SaTokenDynamicConfigurer saTokenDynamicConfigurer;

    public ConfigGroupService(
            SysConfigGroupMapper configGroupMapper,
            SysSmsLogMapper smsLogMapper,
            SysConfigMapper configMapper,
            ObjectMapper objectMapper,
            ConfigCacheService configCacheService,
            EmailDispatchService emailDispatchService,
            SmsDispatchService smsDispatchService,
            PaymentDispatchService paymentDispatchService,
            SaTokenDynamicConfigurer saTokenDynamicConfigurer) {
        this.configGroupMapper = configGroupMapper;
        this.smsLogMapper = smsLogMapper;
        this.configMapper = configMapper;
        this.objectMapper = objectMapper;
        this.configCacheService = configCacheService;
        this.emailDispatchService = emailDispatchService;
        this.smsDispatchService = smsDispatchService;
        this.paymentDispatchService = paymentDispatchService;
        this.saTokenDynamicConfigurer = saTokenDynamicConfigurer;
    }

    public List<ConfigGroupMetaView> list() {
        return configGroupMapper.selectAll().stream()
                .sorted(Comparator.comparingInt(row -> ORDER_INDEX.getOrDefault(row.getGroupCode(), 999)))
                .map(row -> new ConfigGroupMetaView(row.getGroupCode(), row.getGroupName()))
                .toList();
    }

    public ConfigGroupDetailView get(String code) {
        var row = requireGroup(code);
        String configValue = configCacheService.getCached(code)
                .orElseGet(() -> {
                    String fresh = configCacheService.loadFresh(code);
                    return fresh != null ? fresh : row.getConfigValue();
                });
        return new ConfigGroupDetailView(row.getGroupCode(), row.getGroupName(), configValue);
    }

    @Transactional
    public void save(String code, JsonNode body) {
        var row = requireGroup(code);
        try {
            row.setConfigValue(objectMapper.writeValueAsString(body));
        } catch (Exception e) {
            throw ApiExceptions.badRequest("配置内容无效");
        }
        row.setUpdatedAt(Instant.now());
        configGroupMapper.update(row);
        syncAuthConfig(code, row.getConfigValue());
        if ("security".equals(code)) {
            saTokenDynamicConfigurer.apply();
        }
        configCacheService.put(code, row.getConfigValue());
        configCacheService.publishRefresh(code);
    }

    public void refresh() {
        configCacheService.evictAll();
        configCacheService.publishRefresh("*");
        configGroupMapper.selectAll().forEach(group -> {
            if (group.getConfigValue() != null) {
                configCacheService.put(group.getGroupCode(), group.getConfigValue());
            }
        });
        saTokenDynamicConfigurer.apply();
    }

    public void testEmail(String email) {
        if (email == null || email.isBlank()) {
            throw ApiExceptions.conflict("邮箱不能为空");
        }
        emailDispatchService.send(
                email,
                "Somirk邮件测试",
                "这是一封配置测试邮件，如果您收到此邮件，说明 SMTP 配置正确。");
    }

    @Transactional
    public void testSms(String phone) {
        if (phone == null || phone.isBlank()) {
            throw ApiExceptions.conflict("手机号不能为空");
        }
        String code = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 1000000));
        var log = new SysSmsLog();
        log.setId(java.util.UUID.randomUUID());
        log.setPhone(phone);
        log.setContent(code);
        log.setCreateTime(Instant.now());

        RuntimeException failure = null;
        try {
            var result = smsDispatchService.sendVerifyCode(phone, code);
            log.setStatus(result.success() ? 1 : 2);
            log.setProvider(result.provider());
            log.setResultMsg(result.message());
            if (!result.success()) {
                failure = ApiExceptions.conflict(
                        result.message() == null || result.message().isBlank() ? "短信发送失败" : result.message());
            }
        } catch (RuntimeException e) {
            log.setStatus(2);
            log.setProvider("unknown");
            log.setResultMsg(e.getMessage());
            failure = e;
        }
        smsLogMapper.insert(log);
        if (failure != null) {
            throw failure;
        }
    }

    public List<SmsLogView> recentSmsLogs() {
        return smsLogMapper.selectListByQuery(
                        QueryWrapper.create().orderBy("create_time", false).limit(5))
                .stream()
                .map(row -> new SmsLogView(
                        row.getId().toString(),
                        row.getPhone(),
                        row.getContent(),
                        row.getStatus(),
                        formatTime(row.getCreateTime())))
                .toList();
    }

    public KeyPairView generateKeys() {
        try {
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            var pair = generator.generateKeyPair();
            return new KeyPairView(
                    Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()),
                    Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded()),
                    ApiCryptoService.generateAesKeyBase64());
        } catch (Exception e) {
            throw ApiExceptions.conflict("密钥生成失败");
        }
    }

    public PaymentTestView testPayment(String type) {
        var result = paymentDispatchService.test(type);
        return new PaymentTestView(result.orderNo(), result.qrcode(), result.payUrl());
    }

    private SysConfigGroup requireGroup(String code) {
        var row = configGroupMapper.selectOneById(code);
        if (row == null) {
            throw ApiExceptions.notFound("配置分组不存在");
        }
        return row;
    }

    private void syncAuthConfig(String groupCode, String configValue) {
        String configKey = switch (groupCode) {
            case "register" -> "auth.register";
            case "login" -> "auth.login";
            default -> null;
        };
        if (configKey == null) {
            return;
        }
        var existing = configMapper.selectOneByQuery(QueryWrapper.create().where("config_key = ?", configKey));
        if (existing == null) {
            var row = new SysConfig();
            row.setId(java.util.UUID.randomUUID());
            row.setConfigKey(configKey);
            row.setConfigValue(configValue);
            row.setName("register".equals(groupCode) ? "注册配置" : "登录配置");
            row.setRemark("由配置分组同步");
            configMapper.insert(row);
        } else {
            existing.setConfigValue(configValue);
            configMapper.update(existing);
        }
    }

    private static String formatTime(Instant instant) {
        if (instant == null) {
            return "";
        }
        return TIME_FMT.format(instant.atZone(ZONE));
    }
}
