package com.somirk.platform.core.auth.captcha;

import jakarta.validation.constraints.NotBlank;

public record SliderCaptchaCheckRequest(@NotBlank String captchaId, @NotBlank String x) {
}
