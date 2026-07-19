package com.somirk.platform.core.workbench;

import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/workbench")
public class WorkbenchController {
    @GetMapping
    ApiResponse<Map<String, Object>> workbench() {
        return ApiResponse.ok(Map.of(
                "greeting", "欢迎回来，平台管理员",
                "stats", List.of(
                        Map.of("label", "待办事项", "value", 12, "trend", "+3"),
                        Map.of("label", "运行插件", "value", 1, "trend", "稳定"),
                        Map.of("label", "API 可用率", "value", "99.99%", "trend", "+0.02%")
                ),
                "widgets", List.of(
                        Map.of("id", "quick-actions", "title", "快捷操作", "component", "QuickActions", "width", 4, "height", 2),
                        Map.of("id", "activity", "title", "最近动态", "component", "ActivityFeed", "width", 8, "height", 2)
                )
        ), TraceId.current());
    }
}

