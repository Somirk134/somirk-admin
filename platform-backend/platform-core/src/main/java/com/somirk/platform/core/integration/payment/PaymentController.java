package com.somirk.platform.core.integration.payment;

import com.somirk.platform.core.integration.payment.entity.SysPayOrder;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentDispatchService paymentDispatchService;

    public PaymentController(PaymentDispatchService paymentDispatchService) {
        this.paymentDispatchService = paymentDispatchService;
    }

    @PostMapping("/test")
    @PreAuthorize("@permission.check('system:settings:edit')")
    ApiResponse<PaymentTestResult> test(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(paymentDispatchService.test(body == null ? null : body.get("type")), TraceId.current());
    }

    @GetMapping("/{orderNo}")
    @PreAuthorize("@permission.check('system:settings:view')")
    ApiResponse<Map<String, Object>> query(@PathVariable String orderNo) {
        SysPayOrder order = paymentDispatchService.query(orderNo);
        return ApiResponse.ok(toMap(order), TraceId.current());
    }

    @PostMapping("/{orderNo}/refund")
    @PreAuthorize("@permission.check('system:settings:edit')")
    ApiResponse<Map<String, Object>> refund(@PathVariable String orderNo) {
        return ApiResponse.ok(toMap(paymentDispatchService.refund(orderNo)), TraceId.current());
    }

    @PostMapping("/notify/alipay")
    String alipayNotify(@RequestParam Map<String, String> params) {
        return paymentDispatchService.handleAlipayNotify(params);
    }

    @PostMapping("/notify/wechat")
    Map<String, Object> wechatNotify(@RequestBody(required = false) String body) {
        // 微信 APIv3 回调需证书验签；此处接收后由查单补偿。联调时可先用 query 拉齐状态。
        return Map.of("code", "SUCCESS", "message", "成功");
    }

    private static Map<String, Object> toMap(SysPayOrder order) {
        return Map.of(
                "orderNo", order.getOrderNo(),
                "channel", order.getChannel(),
                "amountFen", order.getAmountFen(),
                "subject", order.getSubject(),
                "status", order.getStatus(),
                "providerTradeNo", order.getProviderTradeNo() == null ? "" : order.getProviderTradeNo());
    }
}
