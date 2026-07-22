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
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class WeChatOAuthClient {
    private static final String AUTHORIZE_URL = "https://open.weixin.qq.com/connect/qrconnect";
    private static final String TOKEN_URL = "https://api.weixin.qq.com/sns/oauth2/access_token";

    private final ConfigJsonReader configReader;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public WeChatOAuthClient(ConfigJsonReader configReader, ObjectMapper objectMapper) {
        this.configReader = configReader;
        this.objectMapper = objectMapper;
    }

    public boolean enabled() {
        JsonNode config = providerConfig();
        return config != null && config.path("enabled").asBoolean(false);
    }

    public String buildAuthorizeUrl(String redirectUri, String state) {
        var config = requireEnabled();
        return UriComponentsBuilder.fromUriString(AUTHORIZE_URL)
                .queryParam("appid", text(config, "appId"))
                .queryParam("redirect_uri", redirectUri)
                .queryParam("response_type", "code")
                .queryParam("scope", "snsapi_login")
                .queryParam("state", state)
                .fragment("wechat_redirect")
                .build(true)
                .toUriString();
    }

    public OAuthProfile exchangeCode(String code) {
        var config = requireEnabled();
        var uri = UriComponentsBuilder.fromUriString(TOKEN_URL)
                .queryParam("appid", text(config, "appId"))
                .queryParam("secret", text(config, "appSecret"))
                .queryParam("code", code)
                .queryParam("grant_type", "authorization_code")
                .build(true)
                .toUri();
        try {
            var request = HttpRequest.newBuilder(uri).GET().timeout(Duration.ofSeconds(15)).build();
            var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw ApiExceptions.conflict("微信授权失败");
            }
            JsonNode body = objectMapper.readTree(response.body());
            if (body.hasNonNull("errcode") && body.path("errcode").asInt() != 0) {
                throw ApiExceptions.conflict("微信授权失败：" + body.path("errmsg").asString(""));
            }
            return new OAuthProfile(
                    body.path("openid").asString(""),
                    body.path("unionid").asString(null),
                    null,
                    null);
        } catch (com.somirk.platform.shared.api.BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw ApiExceptions.conflict("微信授权失败: " + exception.getMessage(), exception);
        }
    }

    private JsonNode providerConfig() {
        JsonNode root = configReader.read("thirdParty");
        return root == null ? null : root.path("wechat");
    }

    private JsonNode requireEnabled() {
        if (!enabled()) {
            throw ApiExceptions.conflict("微信登录未启用");
        }
        var config = providerConfig();
        if (text(config, "appId").isBlank() || text(config, "appSecret").isBlank()) {
            throw ApiExceptions.conflict("请先配置微信 AppId 与 AppSecret");
        }
        return config;
    }

    private static String text(JsonNode node, String field) {
        if (node == null) {
            return "";
        }
        String value = node.path(field).asString("");
        return value == null ? "" : value.trim();
    }
}
