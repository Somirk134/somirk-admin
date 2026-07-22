package com.somirk.platform.core.session;

import com.somirk.platform.core.authorization.service.PermissionService;
import com.somirk.platform.core.identity.service.IdentityService;
import com.somirk.platform.core.security.crypto.ApiCryptoService;
import com.somirk.platform.core.session.model.CsrfTokenView;
import com.somirk.platform.core.session.model.SessionCryptoMaterialView;
import com.somirk.platform.core.session.model.SessionUserView;
import com.somirk.platform.core.session.model.SessionView;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/session")
public class SessionController {
    private final IdentityService identityService;
    private final PermissionService permissionService;
    private final ApiCryptoService apiCryptoService;

    public SessionController(
            IdentityService identityService,
            PermissionService permissionService,
            ApiCryptoService apiCryptoService) {
        this.identityService = identityService;
        this.permissionService = permissionService;
        this.apiCryptoService = apiCryptoService;
    }

    @GetMapping
    SessionView current(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        var profile = identityService.requireUserProfile(userId);
        var permissions = permissionService.resolveCodes(userId).stream().sorted().toList();
        var grants = permissionService.resolveGrants(userId);
        return new SessionView(
                true,
                new SessionUserView(
                        profile.id().toString(),
                        profile.username(),
                        profile.displayName() == null ? "" : profile.displayName(),
                        profile.email() == null ? "" : profile.email(),
                        profile.phone() == null ? "" : profile.phone(),
                        profile.avatar() == null ? "" : profile.avatar()),
                permissions,
                grants);
    }

    @GetMapping("/csrf")
    CsrfTokenView csrf(CsrfToken token) {
        return new CsrfTokenView(token.getHeaderName(), token.getToken());
    }

    /** 登录后拉取解密私钥，该接口不参与响应加密 */
    @GetMapping("/crypto-material")
    SessionCryptoMaterialView cryptoMaterial() {
        String privateKey = apiCryptoService.encryptEnabled() ? apiCryptoService.privateKeyBase64() : "";
        String aesKey = apiCryptoService.encryptEnabled() ? apiCryptoService.aesKeyBase64() : "";
        return new SessionCryptoMaterialView(
                privateKey == null ? "" : privateKey,
                aesKey == null ? "" : aesKey);
    }
}
