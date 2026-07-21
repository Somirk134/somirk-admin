package com.somirk.platform.core.security.satoken;

import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/**
 * 将 URL 参数或 Druid 专用 Cookie 中的 Token 注入为请求头，供 Sa-Token 识别。
 * 解决 iframe（如 Druid 控制台）无法携带 Authorization 头的问题。
 */
@Configuration
public class SaTokenRequestTokenConfiguration {
  private static final String DRUID_COOKIE_PATH = "/druid";

  @Bean
  FilterRegistrationBean<SaTokenRequestTokenFilter> saTokenRequestTokenFilterRegistration() {
    var registration = new FilterRegistrationBean<>(new SaTokenRequestTokenFilter());
    registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
    registration.addUrlPatterns("/*");
    return registration;
  }

  static final class SaTokenRequestTokenFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(
        HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
        throws ServletException, IOException {
      String tokenName = StpUtil.getTokenName();
      String headerToken = request.getHeader(tokenName);
      String token = headerToken;
      if (token == null || token.isBlank()) {
        token = request.getParameter(tokenName);
      }
      if (token == null || token.isBlank()) {
        token = readCookie(request, tokenName);
      }
      if (token == null || token.isBlank()) {
        filterChain.doFilter(request, response);
        return;
      }

      if (shouldPersistDruidCookie(request, tokenName)) {
        persistDruidCookie(response, tokenName, token);
      }

      filterChain.doFilter(new TokenHeaderRequestWrapper(request, tokenName, token), response);
    }

    private static boolean shouldPersistDruidCookie(HttpServletRequest request, String tokenName) {
      String uri = request.getRequestURI();
      return uri != null
          && uri.startsWith(DRUID_COOKIE_PATH)
          && request.getParameter(tokenName) != null
          && !request.getParameter(tokenName).isBlank();
    }

    private static void persistDruidCookie(HttpServletResponse response, String tokenName, String token) {
      Cookie cookie = new Cookie(tokenName, token);
      cookie.setPath(DRUID_COOKIE_PATH);
      cookie.setHttpOnly(true);
      cookie.setMaxAge(86400);
      response.addCookie(cookie);
    }

    private static String readCookie(HttpServletRequest request, String tokenName) {
      Cookie[] cookies = request.getCookies();
      if (cookies == null) {
        return null;
      }
      for (Cookie cookie : cookies) {
        if (tokenName.equals(cookie.getName())) {
          return cookie.getValue();
        }
      }
      return null;
    }
  }

  static final class TokenHeaderRequestWrapper extends HttpServletRequestWrapper {
    private final String tokenName;
    private final String token;

    TokenHeaderRequestWrapper(HttpServletRequest request, String tokenName, String token) {
      super(request);
      this.tokenName = tokenName;
      this.token = token;
    }

    @Override
    public String getHeader(String name) {
      if (tokenName.equalsIgnoreCase(name)) {
        return token;
      }
      return super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaders(String name) {
      if (tokenName.equalsIgnoreCase(name)) {
        return Collections.enumeration(List.of(token));
      }
      return super.getHeaders(name);
    }
  }
}
