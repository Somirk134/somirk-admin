package com.somirk.platform.core.auth.oauth;

import com.somirk.platform.shared.api.ApiExceptions;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Component
public class GitHubOAuthClient {
    private final ConfigJsonReader configReader;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public GitHubOAuthClient(ConfigJsonReader configReader, ObjectMapper objectMapper) {
        this.configReader = configReader;
        this.objectMapper = objectMapper;
    }

    public boolean enabled() {
        var c = providerConfig();
        return c != null && c.path("enabled").asBoolean(false);
    }

    public String buildAuthorizeUrl(String redirectUri, String state) {
        var c = requireEnabled();
        return UriComponentsBuilder.fromUriString("https://github.com/login/oauth/authorize")
                .queryParam("client_id", text(c, "clientId"))
                .queryParam("redirect_uri", redirectUri)
                .queryParam("scope", "read:user user:email")
                .queryParam("state", state)
                .build(true).toUriString();
    }

    public OAuthProfile exchangeCode(String code) {
        var c = requireEnabled();
        try {
            var tokenBody = "client_id=" + enc(text(c, "clientId"))
                    + "&client_secret=" + enc(text(c, "clientSecret"))
                    + "&code=" + enc(code);
            var tokenReq = HttpRequest.newBuilder(URI.create("https://github.com/login/oauth/access_token"))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(tokenBody))
                    .timeout(Duration.ofSeconds(15)).build();
            var tokenRes = httpClient.send(tokenReq, HttpResponse.BodyHandlers.ofString());
            JsonNode tokenJson = objectMapper.readTree(tokenRes.body());
            String accessToken = tokenJson.path("access_token").asString("");
            if (accessToken.isBlank()) {
                throw ApiExceptions.conflict("GitHub 授权失败");
            }
            var userReq = HttpRequest.newBuilder(URI.create("https://api.github.com/user"))
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Accept", "application/json")
                    .GET().timeout(Duration.ofSeconds(15)).build();
            var userRes = httpClient.send(userReq, HttpResponse.BodyHandlers.ofString());
            JsonNode user = objectMapper.readTree(userRes.body());
            return new OAuthProfile(
                    String.valueOf(user.path("id").asLong()),
                    null,
                    user.path("login").asString(null),
                    user.path("avatar_url").asString(null));
        } catch (com.somirk.platform.shared.api.BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw ApiExceptions.conflict("GitHub 授权失败: " + e.getMessage(), e);
        }
    }

    private JsonNode providerConfig() {
        JsonNode root = configReader.read("thirdParty");
        return root == null ? null : root.path("github");
    }

    private JsonNode requireEnabled() {
        if (!enabled()) throw ApiExceptions.conflict("GitHub 登录未启用");
        var c = providerConfig();
        if (text(c, "clientId").isBlank() || text(c, "clientSecret").isBlank()) {
            throw ApiExceptions.conflict("请先配置 GitHub Client ID / Secret");
        }
        return c;
    }

    private static String text(JsonNode n, String f) {
        return n == null ? "" : n.path(f).asString("").trim();
    }

    private static String enc(String v) {
        return URLEncoder.encode(v, StandardCharsets.UTF_8);
    }
}
