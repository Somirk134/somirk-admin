package com.somirk.platform.core.integration.email;

import com.somirk.platform.shared.api.ApiExceptions;

import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

@Service
public class EmailDispatchService {
    private static final Logger log = LoggerFactory.getLogger(EmailDispatchService.class);

    private final ConfigJsonReader configReader;

    public EmailDispatchService(ConfigJsonReader configReader) {
        this.configReader = configReader;
    }

    public void send(String to, String subject, String htmlOrText) {
        if (to == null || to.isBlank()) {
            throw ApiExceptions.conflict("收件人邮箱不能为空");
        }
        JsonNode config = requireEmailConfig();
        String host = text(config, "host");
        int port = config.path("port").asInt(465);
        String username = text(config, "username");
        String password = text(config, "password");
        String fromName = text(config, "fromName");
        if (fromName.isBlank()) {
            fromName = "Somirk";
        }
        boolean ssl = config.path("ssl").asBoolean(true);

        JavaMailSenderImpl sender = buildSender(host, port, username, password, ssl);
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setTo(to.trim());
            helper.setSubject(subject == null ? "" : subject);
            helper.setText(htmlOrText == null ? "" : htmlOrText, looksLikeHtml(htmlOrText));
            String from = username.isBlank() ? to.trim() : username.trim();
            helper.setFrom(new InternetAddress(from, fromName, StandardCharsets.UTF_8.name()));
            sender.send(message);
            log.info("邮件已发送至 {}", to);
        } catch (Exception e) {
            log.warn("邮件发送失败: {}", e.getMessage());
            throw ApiExceptions.conflict("邮件发送失败：" + e.getMessage(), e);
        }
    }

    private JsonNode requireEmailConfig() {
        JsonNode config = configReader.read("email");
        if (config == null) {
            throw ApiExceptions.conflict("请先配置并保存邮件参数");
        }
        if (!config.path("enabled").asBoolean(false)) {
            throw ApiExceptions.conflict("请先启用邮件配置后再发送");
        }
        if (text(config, "host").isBlank()) {
            throw ApiExceptions.conflict("请先填写 SMTP 服务器地址");
        }
        return config;
    }

    private static JavaMailSenderImpl buildSender(
            String host, int port, String username, String password, boolean ssl) {
        var sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port);
        sender.setDefaultEncoding(StandardCharsets.UTF_8.name());
        if (!username.isBlank()) {
            sender.setUsername(username);
        }
        if (!password.isBlank()) {
            sender.setPassword(password);
        }

        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");
        if (ssl) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
            props.put("mail.smtp.socketFactory.port", String.valueOf(port));
            props.put("mail.smtp.socketFactory.fallback", "false");
        } else {
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
        }
        return sender;
    }

    private static String text(JsonNode node, String field) {
        String value = node.path(field).asString("");
        return value == null ? "" : value.trim();
    }

    private static boolean looksLikeHtml(String content) {
        if (content == null || content.isBlank()) {
            return false;
        }
        String trimmed = content.trim();
        return trimmed.startsWith("<") && trimmed.contains(">");
    }
}
