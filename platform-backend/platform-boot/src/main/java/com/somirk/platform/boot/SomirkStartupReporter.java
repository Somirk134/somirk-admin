package com.somirk.platform.boot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 在应用完全就绪后输出启动摘要。
 * DispatcherServlet 默认懒加载会在首请求时才打日志，因此延迟输出并配合 load-on-startup。
 */
@Component
public class SomirkStartupReporter implements ApplicationListener<ApplicationReadyEvent>, Ordered {
  private static final Logger log = LoggerFactory.getLogger(SomirkStartupReporter.class);
  private static final long SUMMARY_DELAY_MS = 500L;

  private final AtomicBoolean printed = new AtomicBoolean(false);
  private final Environment environment;
  private final SomirkPlatformProperties properties;
  private final DataSource dataSource;

  public SomirkStartupReporter(
      Environment environment, SomirkPlatformProperties properties, DataSource dataSource) {
    this.environment = environment;
    this.properties = properties;
    this.dataSource = dataSource;
  }

  @Override
  public void onApplicationEvent(ApplicationReadyEvent event) {
    Thread.startVirtualThread(() -> {
      try {
        Thread.sleep(SUMMARY_DELAY_MS);
      } catch (InterruptedException ex) {
        Thread.currentThread().interrupt();
        return;
      }
      if (!printed.compareAndSet(false, true)) {
        return;
      }
      printSummary(event);
    });
  }

  @Override
  public int getOrder() {
    return Ordered.LOWEST_PRECEDENCE;
  }

  private void printSummary(ApplicationReadyEvent event) {
    double seconds = event.getTimeTaken().toMillis() / 1000.0;
    String port = environment.getProperty("server.port", "8080");
    String contextPath = environment.getProperty("server.servlet.context-path", "");
    String profiles = String.join(", ", environment.getActiveProfiles());
    if (!StringUtils.hasText(profiles)) {
      profiles = "default";
    }

    String localUrl = "http://localhost:" + port + normalizeContext(contextPath);
    String dbStatus = probeDatabase();

    List<String> lines = new ArrayList<>();
    lines.add("");
    lines.add(color("bright_magenta", "╔══════════════════════════════════════════════════════════════╗"));
    lines.add(color("bright_magenta", "║") + color("bright_cyan", "   Somirk Admin · 个人开发者快速二开脚手架")
        + color("bright_magenta", "              ║"));
    lines.add(color("bright_magenta", "╠══════════════════════════════════════════════════════════════╣"));
    lines.add(row("版本", properties.getVersion() + " (后端) / " + properties.getFrontendVersion() + " (前端)"));
    lines.add(row("访问", localUrl));
    lines.add(row("环境", profiles));
    lines.add(row("数据库", properties.getDatabaseLabel() + " · " + dbStatus));
    lines.add(row("缓存", properties.getCacheLabel()));
    lines.add(row("耗时", String.format("%.2fs", seconds)));
    lines.add(color("bright_magenta", "╠══════════════════════════════════════════════════════════════╣"));
    lines.add(row("开源", properties.getRepositoryUrl()));
    if (StringUtils.hasText(properties.getContactWechat())) {
      lines.add(row("微信", properties.getContactWechat()));
    }
    if (StringUtils.hasText(properties.getContactEmail())) {
      lines.add(row("邮箱", properties.getContactEmail()));
    }
    lines.add(color("bright_magenta", "╠══════════════════════════════════════════════════════════════╣"));
    lines.add(color("bright_magenta", "║") + color("yellow", "  开源脚手架，仅供学习与本地体验；生产请自行改配置与业务。")
        + color("bright_magenta", "     ║"));
    lines.add(color("bright_magenta", "║") + color("yellow", "  建议 fork 后独立演进，勿直接照搬默认账号与示例数据。")
        + color("bright_magenta", "     ║"));
    lines.add(color("bright_magenta", "╚══════════════════════════════════════════════════════════════╝"));
    lines.add("");

    lines.forEach(log::info);
  }

  private String probeDatabase() {
    try (Connection connection = dataSource.getConnection()) {
      if (connection.isValid(2)) {
        return "已连接";
      }
      return "连接异常";
    } catch (Exception ex) {
      return "未连接";
    }
  }

  private static String normalizeContext(String contextPath) {
    if (!StringUtils.hasText(contextPath) || "/".equals(contextPath)) {
      return "";
    }
    return contextPath.startsWith("/") ? contextPath : "/" + contextPath;
  }

  private static String row(String label, String value) {
    String content = String.format("  %-6s %s", label, value);
    int padding = Math.max(0, 62 - visibleLength(content));
    return color("bright_magenta", "║") + color("bright_white", content) + repeat(' ', padding)
        + color("bright_magenta", "║");
  }

  private static String color(String name, String text) {
    String code = switch (name) {
      case "bright_magenta" -> "\u001B[95m";
      case "bright_cyan" -> "\u001B[96m";
      case "bright_white" -> "\u001B[97m";
      case "yellow" -> "\u001B[93m";
      default -> "";
    };
    return code + text + "\u001B[0m";
  }

  private static String repeat(char ch, int count) {
    return String.valueOf(ch).repeat(Math.max(0, count));
  }

  private static int visibleLength(String text) {
    return text.replaceAll("\u001B\\[[0-9;]*m", "").length();
  }
}
