package com.somirk.platform.boot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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
  private static final int BOX_INNER_WIDTH = 62;
  private static final List<String> BANNER_ART = loadBannerArt();

  private final AtomicBoolean printed = new AtomicBoolean(false);
  private final SomirkPlatformProperties properties;

  public SomirkStartupReporter(SomirkPlatformProperties properties) {
    this.properties = properties;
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
    List<String> lines = new ArrayList<>();
    lines.add("");
    lines.add(color("bright_magenta", "╔══════════════════════════════════════════════════════════════╗"));
    lines.add(color("bright_magenta", "║") + color("bright_cyan", "   Somirk Admin · 个人开发者快速二开脚手架")
        + color("bright_magenta", "              ║"));
    lines.add(color("bright_magenta", "╠══════════════════════════════════════════════════════════════╣"));
    BANNER_ART.forEach(line -> lines.add(bannerRow(line)));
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

  private static List<String> loadBannerArt() {
    try (InputStream input = SomirkStartupReporter.class.getResourceAsStream("/banner.txt")) {
      if (input == null) {
        return defaultBannerArt();
      }
      List<String> fileLines =
          new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8)).lines().toList();
      List<String> art = new ArrayList<>();
      boolean collecting = false;
      for (String line : fileLines) {
        if (line.startsWith("${AnsiColor") && art.isEmpty()) {
          collecting = true;
          continue;
        }
        if (collecting) {
          if (line.startsWith("${")) {
            break;
          }
          if (!line.isBlank()) {
            art.add(line);
          }
        }
      }
      return art.isEmpty() ? defaultBannerArt() : art;
    } catch (IOException ex) {
      return defaultBannerArt();
    }
  }

  private static List<String> defaultBannerArt() {
    return List.of(
        "   _____ __  __ ____  _ ____  _  __    _       _",
        "  / ___//  \\/  |  _ \\| |  _ \\| |/ /   / \\     | |",
        "  \\__ \\| |\\/| | |_) | | |_) | ' /   / _ \\ _  | |",
        " ___/ | |  | |  _ <| |  _ <| . \\  / ___ \\ |_| |",
        "/____/|_|  |_|_| \\_\\_|_| \\_\\_|\\_\\/_/   \\_\\___/");
  }

  private static String row(String label, String value) {
    String content = String.format("  %-6s %s", label, value);
    int padding = Math.max(0, BOX_INNER_WIDTH - visibleLength(content));
    return color("bright_magenta", "║") + color("bright_white", content) + repeat(' ', padding)
        + color("bright_magenta", "║");
  }

  private static String bannerRow(String artLine) {
    int leftPad = Math.max(0, (BOX_INNER_WIDTH - artLine.length()) / 2);
    String content = repeat(' ', leftPad) + artLine;
    int rightPad = Math.max(0, BOX_INNER_WIDTH - artLine.length() - leftPad);
    return color("bright_magenta", "║") + color("bright_magenta", content) + repeat(' ', rightPad)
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
