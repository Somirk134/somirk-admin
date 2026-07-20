package com.somirk.platform.core.auth.captcha;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class CaptchaService {
    private static final String KEY_PREFIX = "somirk:captcha:";
    private static final Duration TTL = Duration.ofMinutes(5);
    private static final String CHARS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;

    private final StringRedisTemplate redisTemplate;
    private final ConcurrentHashMap<String, ExpiringEntry> memoryStore = new ConcurrentHashMap<>();

    public CaptchaService(ObjectProvider<StringRedisTemplate> redisTemplateProvider) {
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
    }

    public CaptchaView create() {
        var code = randomCode(4);
        var captchaId = UUID.randomUUID().toString();
        store(captchaId, code.toUpperCase());
        var imageBase64 = toDataUrl(drawImage(code));
        return new CaptchaView(captchaId, imageBase64);
    }

    public void verifyOrThrow(String captchaId, String code) {
        if (captchaId == null || captchaId.isBlank()) {
            throw new IllegalArgumentException("验证码已失效，请刷新后重试");
        }
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("请输入验证码");
        }
        var expected = load(captchaId);
        if (expected == null) {
            throw new IllegalArgumentException("验证码已失效，请刷新后重试");
        }
        if (!expected.equalsIgnoreCase(code.trim())) {
            throw new IllegalArgumentException("验证码错误");
        }
        delete(captchaId);
    }

    private void store(String captchaId, String code) {
        if (redisTemplate != null) {
            redisTemplate.opsForValue().set(KEY_PREFIX + captchaId, code, TTL);
            return;
        }
        memoryStore.put(captchaId, new ExpiringEntry(code, Instant.now().plus(TTL)));
    }

    private String load(String captchaId) {
        if (redisTemplate != null) {
            return redisTemplate.opsForValue().get(KEY_PREFIX + captchaId);
        }
        var entry = memoryStore.get(captchaId);
        if (entry == null) {
            return null;
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            memoryStore.remove(captchaId);
            return null;
        }
        return entry.value();
    }

    private void delete(String captchaId) {
        if (redisTemplate != null) {
            redisTemplate.delete(KEY_PREFIX + captchaId);
            return;
        }
        memoryStore.remove(captchaId);
    }

    private static String randomCode(int length) {
        var random = ThreadLocalRandom.current();
        var builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return builder.toString();
    }

    private static BufferedImage drawImage(String code) {
        var image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            var random = ThreadLocalRandom.current();
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, WIDTH, HEIGHT);
            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
            for (int i = 0; i < code.length(); i++) {
                graphics.setColor(new Color(random.nextInt(120), random.nextInt(120), random.nextInt(120)));
                graphics.drawString(String.valueOf(code.charAt(i)), 18 + i * 24, 30);
            }
            for (int i = 0; i < 6; i++) {
                graphics.setColor(new Color(random.nextInt(256), random.nextInt(256), random.nextInt(256)));
                graphics.drawLine(
                        random.nextInt(WIDTH),
                        random.nextInt(HEIGHT),
                        random.nextInt(WIDTH),
                        random.nextInt(HEIGHT));
            }
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static String toDataUrl(BufferedImage image) {
        try {
            var output = new ByteArrayOutputStream();
            ImageIO.write(image, "png", output);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (IOException exception) {
            throw new IllegalStateException("验证码图片生成失败", exception);
        }
    }

    private record ExpiringEntry(String value, Instant expiresAt) {
    }
}
