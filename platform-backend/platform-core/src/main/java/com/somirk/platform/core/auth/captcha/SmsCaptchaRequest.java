package com.somirk.platform.core.auth.captcha;

import jakarta.validation.constraints.NotBlank;

public record SmsCaptchaRequest(@NotBlank String phone) {
}
