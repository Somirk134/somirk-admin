package com.somirk.platform.core.integration.sms;

import com.somirk.platform.shared.api.ApiExceptions;

import com.aliyun.dysmsapi20170525.Client;
import com.aliyun.teaopenapi.models.Config;
import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.sms.v20210111.SmsClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class SmsDispatchService {
    private static final Logger log = LoggerFactory.getLogger(SmsDispatchService.class);

    private final ConfigJsonReader configReader;
    private final ObjectMapper objectMapper;

    public SmsDispatchService(ConfigJsonReader configReader, ObjectMapper objectMapper) {
        this.configReader = configReader;
        this.objectMapper = objectMapper;
    }

    public SendResult sendVerifyCode(String phone, String code) {
        if (phone == null || phone.isBlank()) {
            throw ApiExceptions.conflict("手机号不能为空");
        }
        if (code == null || code.isBlank()) {
            throw ApiExceptions.conflict("验证码不能为空");
        }
        JsonNode config = requireSmsConfig();
        String provider = text(config, "provider", "aliyun").toLowerCase();
        return switch (provider) {
            case "aliyun" -> sendAliyun(config, phone, code);
            case "tencent" -> sendTencent(config, phone, code);
            case "qiniu" -> throw ApiExceptions.conflict("七牛云短信暂未接入，请改用阿里云或腾讯云");
            default -> throw ApiExceptions.conflict("不支持的短信服务商：" + provider);
        };
    }

    private JsonNode requireSmsConfig() {
        JsonNode config = configReader.read("sms");
        if (config == null) {
            throw ApiExceptions.conflict("请先配置并保存短信参数");
        }
        if (!config.path("enabled").asBoolean(false)) {
            throw ApiExceptions.conflict("请先启用短信配置后再发送");
        }
        if (text(config, "accessKeyId").isBlank() || text(config, "accessKeySecret").isBlank()) {
            throw ApiExceptions.conflict("请先填写短信 AccessKey 信息");
        }
        if (text(config, "signName").isBlank()) {
            throw ApiExceptions.conflict("请先填写短信签名");
        }
        if (text(config, "templateVerifyCode").isBlank()) {
            throw ApiExceptions.conflict("请先填写验证码短信模板 ID");
        }
        return config;
    }

    private SendResult sendAliyun(JsonNode config, String phone, String code) {
        try {
            Config aliConfig = new Config()
                    .setAccessKeyId(text(config, "accessKeyId"))
                    .setAccessKeySecret(text(config, "accessKeySecret"));
            aliConfig.endpoint = "dysmsapi.aliyuncs.com";
            Client client = new Client(aliConfig);

            com.aliyun.dysmsapi20170525.models.SendSmsRequest request =
                    new com.aliyun.dysmsapi20170525.models.SendSmsRequest()
                    .setPhoneNumbers(normalizePhone(phone))
                    .setSignName(text(config, "signName"))
                    .setTemplateCode(text(config, "templateVerifyCode"))
                    .setTemplateParam(objectMapper.writeValueAsString(java.util.Map.of("code", code)));

            com.aliyun.dysmsapi20170525.models.SendSmsResponse response = client.sendSms(request);
            String bizCode = response.getBody() == null ? "" : nullToEmpty(response.getBody().getCode());
            String bizMessage = response.getBody() == null ? "" : nullToEmpty(response.getBody().getMessage());
            String requestId = response.getBody() == null ? "" : nullToEmpty(response.getBody().getRequestId());
            boolean success = "OK".equalsIgnoreCase(bizCode);
            if (!success) {
                log.warn("阿里云短信发送失败: code={}, message={}, requestId={}", bizCode, bizMessage, requestId);
            }
            return new SendResult(success, "aliyun", success ? "发送成功" : bizMessage, requestId);
        } catch (Exception e) {
            log.warn("阿里云短信发送异常: {}", e.getMessage());
            return new SendResult(false, "aliyun", e.getMessage(), "");
        }
    }

    private SendResult sendTencent(JsonNode config, String phone, String code) {
        String appId = text(config, "tencentAppId");
        if (appId.isBlank()) {
            throw ApiExceptions.conflict("请先填写腾讯云短信 SdkAppId");
        }
        try {
            Credential credential = new Credential(
                    text(config, "accessKeyId"), text(config, "accessKeySecret"));
            SmsClient client = new SmsClient(credential, "ap-guangzhou");

            com.tencentcloudapi.sms.v20210111.models.SendSmsRequest request =
                    new com.tencentcloudapi.sms.v20210111.models.SendSmsRequest();
            request.setSmsSdkAppId(appId);
            request.setSignName(text(config, "signName"));
            request.setTemplateId(text(config, "templateVerifyCode"));
            request.setTemplateParamSet(new String[] {code});
            request.setPhoneNumberSet(new String[] {"+86" + normalizePhone(phone)});

            com.tencentcloudapi.sms.v20210111.models.SendSmsResponse response = client.SendSms(request);
            String requestId = response.getRequestId() == null ? "" : response.getRequestId();
            if (response.getSendStatusSet() != null && response.getSendStatusSet().length > 0) {
                var status = response.getSendStatusSet()[0];
                String statusCode = status.getCode() == null ? "" : status.getCode();
                String statusMessage = status.getMessage() == null ? "" : status.getMessage();
                boolean success = "Ok".equalsIgnoreCase(statusCode);
                if (!success) {
                    log.warn("腾讯云短信发送失败: code={}, message={}, requestId={}",
                            statusCode, statusMessage, requestId);
                }
                return new SendResult(success, "tencent", success ? "发送成功" : statusMessage, requestId);
            }
            return new SendResult(false, "tencent", "未收到发送状态", requestId);
        } catch (TencentCloudSDKException e) {
            log.warn("腾讯云短信发送异常: {}", e.getMessage());
            return new SendResult(false, "tencent", e.getMessage(), e.getRequestId());
        } catch (Exception e) {
            log.warn("腾讯云短信发送异常: {}", e.getMessage());
            return new SendResult(false, "tencent", e.getMessage(), "");
        }
    }

    private static String normalizePhone(String phone) {
        return phone.replaceAll("\\D", "");
    }

    private static String text(JsonNode node, String field) {
        return text(node, field, "");
    }

    private static String text(JsonNode node, String field, String def) {
        String value = node.path(field).asString(def);
        return value == null ? def : value.trim();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
