package com.somirk.platform.core.configgroup;

import tools.jackson.databind.JsonNode;
import com.somirk.platform.core.configgroup.model.ConfigGroupDetailView;
import com.somirk.platform.core.configgroup.model.ConfigGroupMetaView;
import com.somirk.platform.core.configgroup.model.EmailTestRequest;
import com.somirk.platform.core.configgroup.model.KeyPairView;
import com.somirk.platform.core.configgroup.model.PaymentTestRequest;
import com.somirk.platform.core.configgroup.model.PaymentTestView;
import com.somirk.platform.core.configgroup.model.SmsLogView;
import com.somirk.platform.core.configgroup.model.SmsTestRequest;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/config-groups")
public class ConfigGroupController {
    private final ConfigGroupService configGroupService;

    public ConfigGroupController(ConfigGroupService configGroupService) {
        this.configGroupService = configGroupService;
    }

    @GetMapping
    @PreAuthorize("@permission.check('system:settings:view')")
    ApiResponse<List<ConfigGroupMetaView>> list() {
        return ApiResponse.ok(configGroupService.list(), TraceId.current());
    }

    @GetMapping("/sms-logs/recent")
    @PreAuthorize("@permission.check('system:settings:view')")
    ApiResponse<List<SmsLogView>> recentSmsLogs() {
        return ApiResponse.ok(configGroupService.recentSmsLogs(), TraceId.current());
    }

    @GetMapping("/{code}")
    @PreAuthorize("@permission.check('system:settings:view')")
    ApiResponse<ConfigGroupDetailView> get(@PathVariable String code) {
        return ApiResponse.ok(configGroupService.get(code), TraceId.current());
    }

    @PutMapping("/{code}")
    @PreAuthorize("@permission.check('system:settings:edit')")
    ApiResponse<Void> save(@PathVariable String code, @RequestBody JsonNode body) {
        configGroupService.save(code, body);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/refresh")
    @PreAuthorize("@permission.check('system:settings:edit')")
    ApiResponse<Void> refresh() {
        configGroupService.refresh();
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/test-email")
    @PreAuthorize("@permission.check('system:settings:edit')")
    ApiResponse<Void> testEmail(@RequestBody EmailTestRequest request) {
        configGroupService.testEmail(request == null ? null : request.email());
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/test-sms")
    @PreAuthorize("@permission.check('system:settings:edit')")
    ApiResponse<Void> testSms(@RequestBody SmsTestRequest request) {
        configGroupService.testSms(request == null ? null : request.phone());
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/generate-keys")
    @PreAuthorize("@permission.check('system:settings:edit')")
    ApiResponse<KeyPairView> generateKeys() {
        return ApiResponse.ok(configGroupService.generateKeys(), TraceId.current());
    }

    @PostMapping("/test-payment")
    @PreAuthorize("@permission.check('system:settings:edit')")
    ApiResponse<PaymentTestView> testPayment(@RequestBody PaymentTestRequest request) {
        return ApiResponse.ok(
                configGroupService.testPayment(request == null ? null : request.type()),
                TraceId.current());
    }
}
