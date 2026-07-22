package com.somirk.platform.core.integration.payment;

import com.somirk.platform.shared.api.ApiExceptions;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePrecreateRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.request.AlipayTradeRefundRequest;
import com.alipay.api.response.AlipayTradePrecreateResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import com.somirk.platform.core.integration.payment.entity.SysPayOrder;
import com.somirk.platform.core.integration.payment.mapper.SysPayOrderMapper;
import com.wechat.pay.java.core.Config;
import com.wechat.pay.java.core.RSAAutoCertificateConfig;
import com.wechat.pay.java.service.payments.nativepay.NativePayService;
import com.wechat.pay.java.service.payments.nativepay.model.Amount;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayRequest;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayResponse;
import com.wechat.pay.java.service.payments.nativepay.model.QueryOrderByOutTradeNoRequest;
import com.wechat.pay.java.service.refund.RefundService;
import com.wechat.pay.java.service.refund.model.AmountReq;
import com.wechat.pay.java.service.refund.model.CreateRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentDispatchService {
    private static final Logger log = LoggerFactory.getLogger(PaymentDispatchService.class);
    private static final String TEST_SUBJECT = "Somirk配置测试订单";

    private final ConfigJsonReader configReader;
    private final SysPayOrderMapper payOrderMapper;

    public PaymentDispatchService(ConfigJsonReader configReader, SysPayOrderMapper payOrderMapper) {
        this.configReader = configReader;
        this.payOrderMapper = payOrderMapper;
    }

    @Transactional
    public PaymentTestResult test(String type) {
        String normalized = type == null ? "" : type.trim().toLowerCase();
        return switch (normalized) {
            case "wechat" -> createWechatOrder();
            case "alipay" -> createAlipayOrder();
            default -> throw ApiExceptions.badRequest("不支持的支付类型：" + type);
        };
    }

    public SysPayOrder requireOrder(String orderNo) {
        var row = payOrderMapper.selectOneByQuery(QueryWrapper.create().where("order_no = ?", orderNo));
        if (row == null) {
            throw ApiExceptions.notFound("订单不存在");
        }
        return row;
    }

    @Transactional
    public SysPayOrder query(String orderNo) {
        var order = requireOrder(orderNo);
        if ("wechat".equals(order.getChannel())) {
            syncWechat(order);
        } else if ("alipay".equals(order.getChannel())) {
            syncAlipay(order);
        }
        return requireOrder(orderNo);
    }

    @Transactional
    public SysPayOrder refund(String orderNo) {
        var order = requireOrder(orderNo);
        if (!"SUCCESS".equals(order.getStatus())) {
            throw ApiExceptions.conflict("仅支付成功订单可退款");
        }
        if ("wechat".equals(order.getChannel())) {
            refundWechat(order);
        } else if ("alipay".equals(order.getChannel())) {
            refundAlipay(order);
        } else {
            throw ApiExceptions.conflict("不支持的支付渠道");
        }
        order.setStatus("REFUND");
        order.setRefundAt(Instant.now());
        payOrderMapper.update(order);
        return order;
    }

    @Transactional
    public String handleAlipayNotify(Map<String, String> params) {
        JsonNode alipay = requirePaymentConfig().path("alipay");
        try {
            boolean ok = AlipaySignature.rsaCheckV1(
                    new HashMap<>(params),
                    text(alipay, "publicKey"),
                    "UTF-8",
                    text(alipay, "signType").isBlank() ? "RSA2" : text(alipay, "signType"));
            if (!ok) {
                return "failure";
            }
            String orderNo = params.get("out_trade_no");
            String tradeNo = params.get("trade_no");
            String status = params.get("trade_status");
            if ("TRADE_SUCCESS".equals(status) || "TRADE_FINISHED".equals(status)) {
                markPaid(orderNo, tradeNo, params.toString());
            }
            return "success";
        } catch (Exception e) {
            log.warn("支付宝回调验签失败: {}", e.getMessage());
            return "failure";
        }
    }

    @Transactional
    public void markPaid(String orderNo, String providerTradeNo, String raw) {
        var order = requireOrder(orderNo);
        if ("SUCCESS".equals(order.getStatus()) || "REFUND".equals(order.getStatus())) {
            return;
        }
        order.setStatus("SUCCESS");
        order.setProviderTradeNo(providerTradeNo);
        order.setNotifyRaw(raw);
        order.setPaidAt(Instant.now());
        payOrderMapper.update(order);
    }

    private PaymentTestResult createWechatOrder() {
        JsonNode wechat = requirePaymentConfig().path("wechatPay");
        assertWechatReady(wechat);
        String orderNo = "PAY" + System.currentTimeMillis();
        insertOrder(orderNo, "wechat");
        try {
            NativePayService service = wechatNativeService(wechat);
            PrepayRequest request = new PrepayRequest();
            request.setAppid(text(wechat, "appId"));
            request.setMchid(text(wechat, "mchId"));
            request.setDescription(TEST_SUBJECT);
            request.setOutTradeNo(orderNo);
            request.setNotifyUrl(text(wechat, "notifyUrl"));
            Amount amount = new Amount();
            amount.setTotal(1);
            amount.setCurrency("CNY");
            request.setAmount(amount);
            PrepayResponse response = service.prepay(request);
            String codeUrl = response.getCodeUrl();
            if (codeUrl == null || codeUrl.isBlank()) {
                throw ApiExceptions.conflict("微信支付下单失败：未返回 code_url");
            }
            return new PaymentTestResult(orderNo, QrCodeSupport.toDataUrl(codeUrl), codeUrl);
        } catch (com.somirk.platform.shared.api.BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw ApiExceptions.conflict("微信支付测试下单失败：" + e.getMessage(), e);
        }
    }

    private PaymentTestResult createAlipayOrder() {
        JsonNode alipay = requirePaymentConfig().path("alipay");
        assertAlipayReady(alipay);
        String orderNo = "PAY" + System.currentTimeMillis();
        insertOrder(orderNo, "alipay");
        try {
            AlipayClient client = alipayClient(alipay);
            AlipayTradePrecreateRequest request = new AlipayTradePrecreateRequest();
            if (!text(alipay, "notifyUrl").isBlank()) {
                request.setNotifyUrl(text(alipay, "notifyUrl"));
            }
            request.setBizContent(String.format(
                    "{\"out_trade_no\":\"%s\",\"total_amount\":\"0.01\",\"subject\":\"%s\"}",
                    orderNo, TEST_SUBJECT));
            AlipayTradePrecreateResponse response = client.execute(request);
            if (!response.isSuccess()) {
                throw ApiExceptions.conflict("支付宝下单失败：" + response.getSubMsg());
            }
            String qrCode = response.getQrCode();
            if (qrCode == null || qrCode.isBlank()) {
                throw ApiExceptions.conflict("支付宝下单失败：未返回 qr_code");
            }
            return new PaymentTestResult(orderNo, QrCodeSupport.toDataUrl(qrCode), qrCode);
        } catch (com.somirk.platform.shared.api.BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw ApiExceptions.conflict("支付宝测试下单失败：" + e.getMessage(), e);
        }
    }

    private void syncWechat(SysPayOrder order) {
        JsonNode wechat = requirePaymentConfig().path("wechatPay");
        try {
            NativePayService service = wechatNativeService(wechat);
            QueryOrderByOutTradeNoRequest req = new QueryOrderByOutTradeNoRequest();
            req.setMchid(text(wechat, "mchId"));
            req.setOutTradeNo(order.getOrderNo());
            var resp = service.queryOrderByOutTradeNo(req);
            if (resp.getTradeState() != null && "SUCCESS".equalsIgnoreCase(resp.getTradeState().name())) {
                markPaid(order.getOrderNo(), resp.getTransactionId(), String.valueOf(resp));
            }
        } catch (Exception e) {
            log.warn("微信查单失败: {}", e.getMessage());
        }
    }

    private void syncAlipay(SysPayOrder order) {
        JsonNode alipay = requirePaymentConfig().path("alipay");
        try {
            AlipayClient client = alipayClient(alipay);
            AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
            request.setBizContent("{\"out_trade_no\":\"" + order.getOrderNo() + "\"}");
            AlipayTradeQueryResponse response = client.execute(request);
            if (response.isSuccess()
                    && ("TRADE_SUCCESS".equals(response.getTradeStatus())
                    || "TRADE_FINISHED".equals(response.getTradeStatus()))) {
                markPaid(order.getOrderNo(), response.getTradeNo(), response.getBody());
            }
        } catch (Exception e) {
            log.warn("支付宝查单失败: {}", e.getMessage());
        }
    }

    private void refundWechat(SysPayOrder order) {
        JsonNode wechat = requirePaymentConfig().path("wechatPay");
        try {
            Config config = wechatConfig(wechat);
            RefundService refundService = new RefundService.Builder().config(config).build();
            CreateRequest request = new CreateRequest();
            request.setOutTradeNo(order.getOrderNo());
            request.setOutRefundNo("RF" + System.currentTimeMillis());
            request.setReason("配置测试退款");
            AmountReq amount = new AmountReq();
            amount.setRefund(1L);
            amount.setTotal(1L);
            amount.setCurrency("CNY");
            request.setAmount(amount);
            refundService.create(request);
        } catch (Exception e) {
            throw ApiExceptions.conflict("微信退款失败：" + e.getMessage(), e);
        }
    }

    private void refundAlipay(SysPayOrder order) {
        JsonNode alipay = requirePaymentConfig().path("alipay");
        try {
            AlipayClient client = alipayClient(alipay);
            AlipayTradeRefundRequest request = new AlipayTradeRefundRequest();
            request.setBizContent(String.format(
                    "{\"out_trade_no\":\"%s\",\"refund_amount\":\"0.01\",\"refund_reason\":\"配置测试退款\"}",
                    order.getOrderNo()));
            var response = client.execute(request);
            if (!response.isSuccess()) {
                throw ApiExceptions.conflict("支付宝退款失败：" + response.getSubMsg());
            }
        } catch (com.somirk.platform.shared.api.BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw ApiExceptions.conflict("支付宝退款失败：" + e.getMessage(), e);
        }
    }

    private void insertOrder(String orderNo, String channel) {
        var row = new SysPayOrder();
        row.setId(UUID.randomUUID());
        row.setOrderNo(orderNo);
        row.setChannel(channel);
        row.setAmountFen(1);
        row.setSubject(TEST_SUBJECT);
        row.setStatus("CREATED");
        row.setCreatedAt(Instant.now());
        payOrderMapper.insert(row);
    }

    private NativePayService wechatNativeService(JsonNode wechat) {
        return new NativePayService.Builder().config(wechatConfig(wechat)).build();
    }

    private Config wechatConfig(JsonNode wechat) {
        return new RSAAutoCertificateConfig.Builder()
                .merchantId(text(wechat, "mchId"))
                .privateKey(normalizePrivateKey(text(wechat, "privateKey")))
                .merchantSerialNumber(text(wechat, "certSerialNo"))
                .apiV3Key(text(wechat, "apiV3Key"))
                .build();
    }

    private AlipayClient alipayClient(JsonNode alipay) {
        String signType = text(alipay, "signType");
        if (signType.isBlank()) signType = "RSA2";
        String gateway = text(alipay, "gatewayUrl");
        if (gateway.isBlank()) gateway = "https://openapi.alipay.com/gateway.do";
        return new DefaultAlipayClient(
                gateway,
                text(alipay, "appId"),
                normalizePrivateKey(text(alipay, "privateKey")),
                "json",
                "UTF-8",
                text(alipay, "publicKey"),
                signType);
    }

    private void assertWechatReady(JsonNode wechat) {
        if (!wechat.path("enabled").asBoolean(false)) {
            throw ApiExceptions.conflict("请先启用微信支付配置");
        }
        if (text(wechat, "mchId").isBlank() || text(wechat, "appId").isBlank()
                || text(wechat, "apiV3Key").isBlank() || text(wechat, "privateKey").isBlank()
                || text(wechat, "certSerialNo").isBlank()) {
            throw ApiExceptions.conflict("微信支付凭证不完整，请填写商户号、AppId、APIv3 密钥、私钥和证书序列号");
        }
        if (text(wechat, "notifyUrl").isBlank()) {
            throw ApiExceptions.conflict("请先填写微信支付回调地址 notifyUrl");
        }
    }

    private void assertAlipayReady(JsonNode alipay) {
        if (!alipay.path("enabled").asBoolean(false)) {
            throw ApiExceptions.conflict("请先启用支付宝配置");
        }
        if (text(alipay, "appId").isBlank() || text(alipay, "privateKey").isBlank()
                || text(alipay, "publicKey").isBlank()) {
            throw ApiExceptions.conflict("支付宝凭证不完整，请填写 AppId、应用私钥和支付宝公钥");
        }
    }

    private JsonNode requirePaymentConfig() {
        JsonNode config = configReader.read("payment");
        if (config == null) {
            throw ApiExceptions.conflict("请先配置并保存支付参数");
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
