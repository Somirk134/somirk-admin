package com.somirk.platform.core.integration.payment;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.request.AlipayTradePrecreateRequest;
import com.alipay.api.response.AlipayTradePrecreateResponse;
import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import com.wechat.pay.java.core.Config;
import com.wechat.pay.java.core.RSAAutoCertificateConfig;
import com.wechat.pay.java.service.payments.nativepay.NativePayService;
import com.wechat.pay.java.service.payments.nativepay.model.Amount;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayRequest;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

@Service
public class PaymentDispatchService {
    private static final Logger log = LoggerFactory.getLogger(PaymentDispatchService.class);
    private static final String TEST_SUBJECT = "Somirk配置测试订单";
    private static final String TEST_AMOUNT = "0.01";

    private final ConfigJsonReader configReader;

    public PaymentDispatchService(ConfigJsonReader configReader) {
        this.configReader = configReader;
    }

    public PaymentTestResult test(String type) {
        String normalized = type == null ? "" : type.trim().toLowerCase();
        return switch (normalized) {
            case "wechat" -> testWechatPay();
            case "alipay" -> testAlipay();
            default -> throw new IllegalArgumentException("不支持的支付类型：" + type);
        };
    }

    private PaymentTestResult testWechatPay() {
        JsonNode config = requirePaymentConfig();
        JsonNode wechat = config.path("wechatPay");
        if (!wechat.path("enabled").asBoolean(false)) {
            throw new IllegalStateException("请先启用微信支付配置");
        }

        String mchId = text(wechat, "mchId");
        String appId = text(wechat, "appId");
        String apiV3Key = text(wechat, "apiV3Key");
        String privateKey = text(wechat, "privateKey");
        String certSerialNo = text(wechat, "certSerialNo");
        String notifyUrl = text(wechat, "notifyUrl");

        if (mchId.isBlank() || appId.isBlank() || apiV3Key.isBlank()
                || privateKey.isBlank() || certSerialNo.isBlank()) {
            throw new IllegalStateException("微信支付凭证不完整，请填写商户号、AppId、APIv3 密钥、私钥和证书序列号");
        }
        if (notifyUrl.isBlank()) {
            throw new IllegalStateException("请先填写微信支付回调地址 notifyUrl");
        }

        String orderNo = "PAY" + System.currentTimeMillis();
        try {
            Config payConfig = new RSAAutoCertificateConfig.Builder()
                    .merchantId(mchId)
                    .privateKey(normalizePrivateKey(privateKey))
                    .merchantSerialNumber(certSerialNo)
                    .apiV3Key(apiV3Key)
                    .build();
            NativePayService service = new NativePayService.Builder().config(payConfig).build();

            PrepayRequest request = new PrepayRequest();
            request.setAppid(appId);
            request.setMchid(mchId);
            request.setDescription(TEST_SUBJECT);
            request.setOutTradeNo(orderNo);
            request.setNotifyUrl(notifyUrl);
            Amount amount = new Amount();
            amount.setTotal(1);
            amount.setCurrency("CNY");
            request.setAmount(amount);

            PrepayResponse response = service.prepay(request);
            String codeUrl = response.getCodeUrl();
            if (codeUrl == null || codeUrl.isBlank()) {
                throw new IllegalStateException("微信支付下单失败：未返回 code_url");
            }
            return new PaymentTestResult(orderNo, QrCodeSupport.toDataUrl(codeUrl), codeUrl);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.warn("微信支付测试下单失败: {}", e.getMessage());
            throw new IllegalStateException("微信支付测试下单失败：" + e.getMessage());
        }
    }

    private PaymentTestResult testAlipay() {
        JsonNode config = requirePaymentConfig();
        JsonNode alipay = config.path("alipay");
        if (!alipay.path("enabled").asBoolean(false)) {
            throw new IllegalStateException("请先启用支付宝配置");
        }

        String appId = text(alipay, "appId");
        String privateKey = text(alipay, "privateKey");
        String publicKey = text(alipay, "publicKey");
        String signType = text(alipay, "signType");
        String gatewayUrl = text(alipay, "gatewayUrl");
        if (signType.isBlank()) {
            signType = "RSA2";
        }
        if (gatewayUrl.isBlank()) {
            gatewayUrl = "https://openapi.alipay.com/gateway.do";
        }

        if (appId.isBlank() || privateKey.isBlank() || publicKey.isBlank()) {
            throw new IllegalStateException("支付宝凭证不完整，请填写 AppId、应用私钥和支付宝公钥");
        }

        String orderNo = "PAY" + System.currentTimeMillis();
        try {
            AlipayClient client = new DefaultAlipayClient(
                    gatewayUrl, appId, normalizePrivateKey(privateKey), "json", "UTF-8", publicKey, signType);
            AlipayTradePrecreateRequest request = new AlipayTradePrecreateRequest();
            request.setBizContent(String.format(
                    "{\"out_trade_no\":\"%s\",\"total_amount\":\"%s\",\"subject\":\"%s\"}",
                    orderNo, TEST_AMOUNT, TEST_SUBJECT));

            AlipayTradePrecreateResponse response = client.execute(request);
            if (!response.isSuccess()) {
                throw new IllegalStateException("支付宝下单失败：" + response.getSubMsg());
            }
            String qrCode = response.getQrCode();
            if (qrCode == null || qrCode.isBlank()) {
                throw new IllegalStateException("支付宝下单失败：未返回 qr_code");
            }
            return new PaymentTestResult(orderNo, QrCodeSupport.toDataUrl(qrCode), qrCode);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.warn("支付宝测试下单失败: {}", e.getMessage());
            throw new IllegalStateException("支付宝测试下单失败：" + e.getMessage());
        }
    }

    private JsonNode requirePaymentConfig() {
        JsonNode config = configReader.read("payment");
        if (config == null) {
            throw new IllegalStateException("请先配置并保存支付参数");
        }
        return config;
    }

    private static String text(JsonNode node, String field) {
        String value = node.path(field).asString("");
        return value == null ? "" : value.trim();
    }

    private static String normalizePrivateKey(String privateKey) {
        String normalized = privateKey.replace("\\n", "\n").trim();
        if (normalized.contains("BEGIN")) {
            return normalized;
        }
        return "-----BEGIN PRIVATE KEY-----\n" + normalized + "\n-----END PRIVATE KEY-----";
    }
}
