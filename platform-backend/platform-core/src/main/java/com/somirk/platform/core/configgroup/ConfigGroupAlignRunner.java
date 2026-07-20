package com.somirk.platform.core.configgroup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 确保系统配置分组与前端 mock defaultConfigGroups 对齐（缺则补）。
 * 若表尚未由 Flyway 创建，会幂等建表，避免拖垮启动。
 */
@Component
@Order(40)
public class ConfigGroupAlignRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(ConfigGroupAlignRunner.class);

    private static final List<SeedGroup> SEEDS = List.of(
            g("system", "系统配置",
                    "{\"siteName\":\"Somirk Admin\",\"siteDescription\":\"个人开发者后台脚手架\",\"siteLogo\":\"\",\"copyright\":\"© Somirk\",\"icp\":\"\",\"watermarkEnabled\":false,\"watermarkType\":\"username\",\"watermarkCustomText\":\"\",\"watermarkOpacity\":0.1}"),
            g("register", "注册配置",
                    "{\"enabled\":true,\"verifyEmail\":false,\"verifyPhone\":false,\"defaultRole\":\"user\",\"needAudit\":true}"),
            g("login", "登录配置",
                    "{\"captchaEnabled\":true,\"captchaType\":\"image\",\"maxRetryCount\":5,\"lockTime\":30,\"rememberMe\":true}"),
            g("password", "密码配置",
                    "{\"minLength\":6,\"maxLength\":20,\"requireUppercase\":false,\"requireLowercase\":false,\"requireNumber\":true,\"requireSpecial\":false,\"expireDays\":0}"),
            g("email", "邮件配置",
                    "{\"enabled\":false,\"host\":\"smtp.qq.com\",\"port\":465,\"username\":\"\",\"password\":\"\",\"fromName\":\"Somirk\",\"ssl\":true}"),
            g("emailTemplate", "邮件模板",
                    "{\"verifyCode\":\"验证码：{code}\",\"resetPassword\":\"重置码：{code}\",\"welcome\":\"欢迎加入 {siteName}\"}"),
            g("sms", "短信配置",
                    "{\"enabled\":false,\"provider\":\"aliyun\",\"accessKeyId\":\"\",\"accessKeySecret\":\"\",\"signName\":\"\",\"tencentAppId\":\"\",\"templateVerifyCode\":\"\",\"templateResetPassword\":\"\",\"templateNotice\":\"\"}"),
            g("storage", "文件存储",
                    "{\"provider\":\"local\",\"domain\":\"\",\"localPath\":\"./uploads\",\"maxSize\":100,\"allowTypes\":\"jpg,jpeg,png,gif,webp,bmp,ico,svg,pdf,doc,docx,xls,xlsx,ppt,pptx,txt,md,zip,rar,7z,mp3,mp4,avi,mov\",\"minioEndpoint\":\"\",\"minioAccessKey\":\"\",\"minioSecretKey\":\"\",\"minioBucket\":\"\",\"aliyunEndpoint\":\"\",\"aliyunAccessKey\":\"\",\"aliyunSecretKey\":\"\",\"aliyunBucket\":\"\",\"tencentSecretId\":\"\",\"tencentSecretKey\":\"\",\"tencentBucket\":\"\",\"tencentRegion\":\"\",\"rustfsEndpoint\":\"\",\"rustfsAccessKey\":\"\",\"rustfsSecretKey\":\"\",\"rustfsBucket\":\"\"}"),
            g("push", "推送配置",
                    "{\"dingtalk\":{\"signName\":\"\",\"tokenId\":\"\"},\"feishu\":{\"signName\":\"\",\"tokenId\":\"\"},\"wechat_work\":{\"signName\":\"\",\"tokenId\":\"\"}}"),
            g("thirdParty", "第三方登录",
                    "{\"wechat\":{\"enabled\":false,\"appId\":\"\",\"appSecret\":\"\"},\"alipay\":{\"enabled\":false,\"appId\":\"\",\"privateKey\":\"\",\"publicKey\":\"\"},\"github\":{\"enabled\":false,\"clientId\":\"\",\"clientSecret\":\"\"}}"),
            g("payment", "支付配置",
                    "{\"wechatPay\":{\"enabled\":false,\"mchId\":\"\",\"appId\":\"\",\"apiV3Key\":\"\",\"privateKey\":\"\",\"certSerialNo\":\"\",\"notifyUrl\":\"\"},\"alipay\":{\"enabled\":false,\"appId\":\"\",\"privateKey\":\"\",\"publicKey\":\"\",\"signType\":\"RSA2\",\"gatewayUrl\":\"https://openapi.alipay.com/gateway.do\",\"notifyUrl\":\"\"}}"),
            g("security", "安全配置",
                    "{\"encryptEnabled\":false,\"encryptScope\":\"partial\",\"encryptPublicKey\":\"\",\"encryptPrivateKey\":\"\",\"disableDevtool\":false,\"tokenName\":\"Authorization\",\"tokenTimeout\":86400,\"tokenActiveTimeout\":86400,\"tokenIsConcurrent\":true,\"tokenIsShare\":true,\"tokenStyle\":\"uuid\",\"tokenIsLog\":false,\"tokenIsReadHeader\":true,\"tokenIsPrint\":true,\"sessionTimeout\":86400,\"concurrentLogin\":true}")
    );

    private final JdbcTemplate jdbcTemplate;

    public ConfigGroupAlignRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            ensureTable();
        } catch (DataAccessException ex) {
            log.warn("跳过配置分组对齐：无法创建/检查 sys_config_group（{}）", ex.getMostSpecificCause().getMessage());
            return;
        }

        int inserted = 0;
        for (var seed : SEEDS) {
            Integer exists = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_config_group WHERE group_code = ?",
                    Integer.class,
                    seed.code());
            if (exists != null && exists > 0) {
                continue;
            }
            jdbcTemplate.update(
                    "INSERT INTO sys_config_group (group_code, group_name, config_value) VALUES (?, ?, ?)",
                    seed.code(),
                    seed.name(),
                    seed.value());
            inserted++;
        }
        if (inserted > 0) {
            log.info("已补齐 {} 个系统配置分组（对齐 mock）", inserted);
        }
    }

    private void ensureTable() {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.TABLES
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_config_group'
                """,
                Integer.class);
        if (count != null && count > 0) {
            return;
        }
        log.warn("sys_config_group 不存在，正在幂等建表（Flyway 可能尚未执行到 V7）");
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS sys_config_group
                (
                    group_code   VARCHAR(64)  NOT NULL PRIMARY KEY,
                    group_name   VARCHAR(128) NOT NULL,
                    config_value LONGTEXT     NOT NULL,
                    updated_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                        ON UPDATE CURRENT_TIMESTAMP(3)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """);
    }

    private static SeedGroup g(String code, String name, String value) {
        return new SeedGroup(code, name, value);
    }

    private record SeedGroup(String code, String name, String value) {
    }
}
