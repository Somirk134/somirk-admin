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
    List<ConfigGroupMetaView> list() {
        return configGroupService.list();
    }

    @GetMapping("/sms-logs/recent")
    @PreAuthorize("@permission.check('system:settings:view')")
    List<SmsLogView> recentSmsLogs() {
        return configGroupService.recentSmsLogs();
    }

    @GetMapping("/{code}")
    @PreAuthorize("@permission.check('system:settings:view')")
    ConfigGroupDetailView get(@PathVariable String code) {
        return configGroupService.get(code);
    }

    @PutMapping("/{code}")
    @PreAuthorize("@permission.check('system:settings:edit')")
    void save(@PathVariable String code, @RequestBody JsonNode body) {
        configGroupService.save(code, body);
        
    }

    @PostMapping("/refresh")
    @PreAuthorize("@permission.check('system:settings:edit')")
    void refresh() {
        configGroupService.refresh();
        
    }

    @PostMapping("/test-email")
    @PreAuthorize("@permission.check('system:settings:edit')")
    void testEmail(@RequestBody EmailTestRequest request) {
        configGroupService.testEmail(request == null ? null : request.email());
        
    }

    @PostMapping("/test-sms")
    @PreAuthorize("@permission.check('system:settings:edit')")
    void testSms(@RequestBody SmsTestRequest request) {
        configGroupService.testSms(request == null ? null : request.phone());
        
    }

    @PostMapping("/generate-keys")
    @PreAuthorize("@permission.check('system:settings:edit')")
    KeyPairView generateKeys() {
        return configGroupService.generateKeys();
    }

    @PostMapping("/test-payment")
    @PreAuthorize("@permission.check('system:settings:edit')")
    PaymentTestView testPayment(@RequestBody PaymentTestRequest request) {
        return 
                configGroupService.testPayment(request == null ? null : request.type());
    }
}
