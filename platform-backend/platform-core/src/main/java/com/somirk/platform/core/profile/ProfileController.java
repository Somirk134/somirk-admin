package com.somirk.platform.core.profile;

import com.somirk.platform.core.profile.model.PasswordChangeRequest;
import com.somirk.platform.core.profile.model.ProfileUpdateRequest;
import com.somirk.platform.core.profile.model.ProfileView;
import com.somirk.platform.core.session.SessionSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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
    ProfileView current(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return profileService.getProfile(userId);
    }

    @PutMapping
    ProfileView update(
            Authentication authentication, HttpServletRequest request, @Valid @RequestBody ProfileUpdateRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return profileService.updateProfile(userId, body);
    }

    @PutMapping("/password")
    void changePassword(
            Authentication authentication, HttpServletRequest request, @Valid @RequestBody PasswordChangeRequest body) {
        var userId = SessionSupport.requireUserId(request, authentication);
        profileService.changePassword(userId, body);
        
    }
}
