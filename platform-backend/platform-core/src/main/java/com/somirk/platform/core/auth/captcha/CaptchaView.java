package com.somirk.platform.core.auth.captcha;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.ALWAYS)
public class CaptchaView {
    private String captchaId;
    private String imageBase64;
    private String type;
    private String phoneHint;
    private String sliderBase64;
    private Integer sliderY;

    public CaptchaView() {
    }

    public CaptchaView(String captchaId, String imageBase64, String type, String phoneHint, String sliderBase64, Integer sliderY) {
        this.captchaId = captchaId;
        this.imageBase64 = imageBase64;
        this.type = type;
        this.phoneHint = phoneHint;
        this.sliderBase64 = sliderBase64;
        this.sliderY = sliderY;
    }

    public static CaptchaView image(String captchaId, String imageBase64) {
        return new CaptchaView(captchaId, imageBase64, "image", null, null, null);
    }

    public static CaptchaView slider(String captchaId, String backgroundBase64, String pieceBase64, int sliderY) {
        return new CaptchaView(captchaId, backgroundBase64, "slider", null, pieceBase64, sliderY);
    }

    public static CaptchaView sms(String captchaId, String phoneHint) {
        return new CaptchaView(captchaId, "", "sms", phoneHint, null, null);
    }

    public String getCaptchaId() {
        return captchaId;
    }

    public void setCaptchaId(String captchaId) {
        this.captchaId = captchaId;
    }

    public String getImageBase64() {
        return imageBase64;
    }

    public void setImageBase64(String imageBase64) {
        this.imageBase64 = imageBase64;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getPhoneHint() {
        return phoneHint;
    }

    public void setPhoneHint(String phoneHint) {
        this.phoneHint = phoneHint;
    }

    public String getSliderBase64() {
        return sliderBase64;
    }

    public void setSliderBase64(String sliderBase64) {
        this.sliderBase64 = sliderBase64;
    }

    public Integer getSliderY() {
        return sliderY;
    }

    public void setSliderY(Integer sliderY) {
        this.sliderY = sliderY;
    }
}
