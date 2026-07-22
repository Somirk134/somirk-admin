package com.somirk.platform.core.integration.payment;

import com.somirk.platform.core.integration.payment.entity.SysPayOrder;
import jakarta.validation.Valid;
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
    PaymentTestResult test(@Valid @RequestBody PaymentTestRequest body) {
        return paymentDispatchService.test(body == null ? null : body.type());
    }

    @GetMapping("/{orderNo}")
    @PreAuthorize("@permission.check('system:settings:view')")
    PaymentOrderView query(@PathVariable String orderNo) {
        return toView(paymentDispatchService.query(orderNo));
    }

    @PostMapping("/{orderNo}/refund")
    @PreAuthorize("@permission.check('system:settings:edit')")
    PaymentOrderView refund(@PathVariable String orderNo) {
        return toView(paymentDispatchService.refund(orderNo));
    }

    @PostMapping("/notify/alipay")
    String alipayNotify(@RequestParam Map<String, String> params) {
        return paymentDispatchService.handleAlipayNotify(params);
    }

    @PostMapping("/notify/wechat")
    WechatNotifyResponse wechatNotify(@RequestBody(required = false) String body) {
        return new WechatNotifyResponse("SUCCESS", "成功");
    }

    private static PaymentOrderView toView(SysPayOrder order) {
        return new PaymentOrderView(
                order.getOrderNo(),
                order.getChannel(),
                order.getAmountFen(),
                order.getSubject(),
                order.getStatus(),
                order.getProviderTradeNo() == null ? "" : order.getProviderTradeNo());
    }
}
