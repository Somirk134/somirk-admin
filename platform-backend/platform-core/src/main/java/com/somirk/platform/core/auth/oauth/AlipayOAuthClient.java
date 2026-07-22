package com.somirk.platform.core.auth.oauth;

import com.somirk.platform.shared.api.ApiExceptions;

import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.request.AlipaySystemOauthTokenRequest;
import com.alipay.api.request.AlipayUserInfoShareRequest;
import tools.jackson.databind.JsonNode;
import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class AlipayOAuthClient {
    private final ConfigJsonReader configReader;

    public AlipayOAuthClient(ConfigJsonReader configReader) {
        this.configReader = configReader;
    }

    public boolean enabled() {
        var c = providerConfig();
        return c != null && c.path("enabled").asBoolean(false);
    }

    public String buildAuthorizeUrl(String redirectUri, String state) {
        var c = requireEnabled();
        return UriComponentsBuilder.fromUriString("https://openauth.alipay.com/oauth2/publicAppAuthorize.htm")
                .queryParam("app_id", text(c, "appId"))
                .queryParam("scope", "auth_user")
                .queryParam("redirect_uri", redirectUri)
                .queryParam("state", state)
                .build(true).toUriString();
    }

    public OAuthProfile exchangeCode(String code) {
        var c = requireEnabled();
        try {
            var client = new DefaultAlipayClient(
                    "https://openapi.alipay.com/gateway.do",
                    text(c, "appId"),
                    text(c, "privateKey"),
                    "json",
                    "UTF-8",
                    text(c, "publicKey"),
                    "RSA2");
            var tokenReq = new AlipaySystemOauthTokenRequest();
            tokenReq.setGrantType("authorization_code");
            tokenReq.setCode(code);
            var tokenRes = client.execute(tokenReq);
            if (tokenRes == null || !tokenRes.isSuccess()) {
                throw ApiExceptions.conflict("支付宝授权失败：" + (tokenRes == null ? "" : tokenRes.getSubMsg()));
            }
            String userId = tokenRes.getUserId();
            String nick = null;
            String avatar = null;
            try {
                var infoReq = new AlipayUserInfoShareRequest();
                var infoRes = client.execute(infoReq, tokenRes.getAccessToken());
                if (infoRes != null && infoRes.isSuccess()) {
                    nick = infoRes.getNickName();
                    avatar = infoRes.getAvatar();
                }
            } catch (Exception ignored) {
            }
            return new OAuthProfile(userId, null, nick, avatar);
        } catch (com.somirk.platform.shared.api.BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw ApiExceptions.conflict("支付宝授权失败: " + e.getMessage(), e);
        }
    }

    private JsonNode providerConfig() {
        JsonNode root = configReader.read("thirdParty");
        return root == null ? null : root.path("alipay");
    }

    private JsonNode requireEnabled() {
        if (!enabled()) throw ApiExceptions.conflict("支付宝登录未启用");
        var c = providerConfig();
        if (text(c, "appId").isBlank() || text(c, "privateKey").isBlank() || text(c, "publicKey").isBlank()) {
            throw ApiExceptions.conflict("请先配置支付宝 AppId / 密钥");
        }
        return c;
    }

    private static String text(JsonNode n, String f) {
        return n == null ? "" : n.path(f).asString("").trim();
    }
}
