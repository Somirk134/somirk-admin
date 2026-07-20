package com.somirk.platform.core.profile;

import com.somirk.platform.core.profile.model.PasswordChangeRequest;
import com.somirk.platform.core.profile.model.ProfileUpdateRequest;
import com.somirk.platform.core.profile.model.ProfileView;
import com.somirk.platform.core.session.SessionSupport;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {
    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    ApiResponse<ProfileView> current(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(profileService.getProfile(userId), TraceId.current());
    }

    @PutMapping
    ApiResponse<ProfileView> update(
            Authentication authentication, HttpServletRequest request, @RequestBody ProfileUpdateRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(profileService.updateProfile(userId, body), TraceId.current());
    }

    @PutMapping("/password")
    ApiResponse<Void> changePassword(
            Authentication authentication, HttpServletRequest request, @RequestBody PasswordChangeRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        profileService.changePassword(userId, body);
        return ApiResponse.ok(null, TraceId.current());
    }
}
