package com.somirk.platform.core.auth.captcha;

import com.somirk.platform.shared.api.ApiExceptions;

import com.somirk.platform.core.auth.support.AuthConfigSupport;
import com.somirk.platform.core.integration.sms.SmsDispatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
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
    private static final Logger log = LoggerFactory.getLogger(CaptchaService.class);
    private static final String KEY_PREFIX = "somirk:captcha:";
    private static final String META_PREFIX = "somirk:captcha:meta:";
    private static final String SMS_RATE_PREFIX = "somirk:captcha:sms:rate:";
    private static final Duration TTL = Duration.ofMinutes(5);
    private static final Duration SMS_RATE_TTL = Duration.ofSeconds(60);
    private static final String CHARS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final int SLIDER_BG_W = 320;
    private static final int SLIDER_BG_H = 160;
    private static final int SLIDER_PIECE = 48;
    private static final int SLIDER_PAD = 10;
    private static final int SLIDER_TOLERANCE = 8;

    private final StringRedisTemplate redisTemplate;
    private final SmsDispatchService smsDispatchService;
    private final AuthConfigSupport authConfigSupport;
    private final ConcurrentHashMap<String, ExpiringEntry> memoryStore = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ExpiringEntry> memoryMetaStore = new ConcurrentHashMap<>();

    public CaptchaService(
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            SmsDispatchService smsDispatchService,
            AuthConfigSupport authConfigSupport) {
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
        this.smsDispatchService = smsDispatchService;
        this.authConfigSupport = authConfigSupport;
    }

    public CaptchaView createByType(String type, String phone) {
        var resolved = resolveType(type);
        return switch (resolved) {
            case "slider" -> createSlider();
            case "sms" -> createSms(phone);
            default -> createImage();
        };
    }

    public CaptchaView createImage() {
        var code = randomCode(4);
        var captchaId = UUID.randomUUID().toString();
        store(captchaId, code.toUpperCase(), "image");
        return CaptchaView.image(captchaId, toDataUrl(drawImage(code)));
    }

    public CaptchaView createSlider() {
        var random = ThreadLocalRandom.current();
        int piece = SLIDER_PIECE;
        int pad = SLIDER_PAD;
        int targetX = random.nextInt(piece + 30, SLIDER_BG_W - piece - pad - 16);
        int targetY = random.nextInt(18, SLIDER_BG_H - piece - pad - 18);
        var captchaId = UUID.randomUUID().toString();
        // 前端上报拼图块左边缘坐标（含 padding）
        store(captchaId, "SLIDER:" + (targetX - pad), "slider");
        var puzzle = drawSliderPuzzle(targetX, targetY, piece, pad);
        return CaptchaView.slider(
                captchaId,
                toDataUrl(puzzle.background()),
                toDataUrl(puzzle.piece()),
                targetY - pad);
    }

    public CaptchaView createSms(String phone) {
        if (phone == null || phone.isBlank()) {
            throw ApiExceptions.badRequest("请输入手机号");
        }
        assertSmsRateLimit(phone.trim());
        var code = String.format("%06d", ThreadLocalRandom.current().nextInt(0, 1_000_000));
        var captchaId = UUID.randomUUID().toString();
        var result = smsDispatchService.sendVerifyCode(phone.trim(), code);
        if (!result.success()) {
            throw ApiExceptions.conflict(result.message() == null || result.message().isBlank()
                    ? "短信发送失败"
                    : result.message());
        }
        store(captchaId, code, "sms");
        markSmsSent(phone.trim());
        return CaptchaView.sms(captchaId, maskPhone(phone.trim()));
    }

    public void checkSliderOrThrow(String captchaId, String submitted) {
        if (captchaId == null || captchaId.isBlank()) {
            throw ApiExceptions.badRequest("验证码已失效，请刷新后重试");
        }
        if (submitted == null || submitted.isBlank()) {
            throw ApiExceptions.badRequest("请拖动滑块完成拼图");
        }
        var type = loadMeta(captchaId);
        if (!"slider".equals(type)) {
            throw ApiExceptions.badRequest("验证码已失效，请刷新后重试");
        }
        var expected = load(captchaId);
        if (expected == null) {
            throw ApiExceptions.badRequest("验证码已失效，请刷新后重试");
        }
        log.info("滑块预校验 captchaId={} submittedX={}", captchaId, submitted.trim());
        verifySlider(expected, submitted.trim());
        log.info("滑块预校验通过 captchaId={} submittedX={}", captchaId, submitted.trim());
    }

    public void verifyOrThrow(String captchaId, String code) {
        if (captchaId == null || captchaId.isBlank()) {
            throw ApiExceptions.badRequest("验证码已失效，请刷新后重试");
        }
        if (code == null || code.isBlank()) {
            throw ApiExceptions.badRequest("请输入验证码");
        }
        var type = loadMeta(captchaId);
        if (type == null) {
            type = "image";
        }
        var expected = load(captchaId);
        if (expected == null) {
            throw ApiExceptions.badRequest("验证码已失效，请刷新后重试");
        }
        if ("slider".equals(type)) {
            verifySlider(expected, code.trim());
        } else if (!expected.equalsIgnoreCase(code.trim())) {
            throw ApiExceptions.badRequest("验证码错误");
        }
        delete(captchaId);
    }

    private String resolveType(String type) {
        if (type != null && !type.isBlank()) {
            return type.trim().toLowerCase();
        }
        return authConfigSupport.loginConfig().captchaType();
    }

    private void verifySlider(String stored, String submitted) {
        if (!stored.startsWith("SLIDER:")) {
            throw ApiExceptions.badRequest("验证码已失效，请刷新后重试");
        }
        int targetX;
        int parsedX;
        try {
            targetX = Integer.parseInt(stored.substring("SLIDER:".length()));
            parsedX = Integer.parseInt(submitted);
        } catch (NumberFormatException exception) {
            throw ApiExceptions.badRequest("滑块验证失败");
        }
        if (Math.abs(parsedX - targetX) > SLIDER_TOLERANCE) {
            log.warn("滑块预校验失败 targetX={} submitted={} diff={}", targetX, parsedX, Math.abs(parsedX - targetX));
            throw ApiExceptions.badRequest("滑块验证失败，请重试");
        }
    }

    private void assertSmsRateLimit(String phone) {
        var key = SMS_RATE_PREFIX + phone;
        if (redisTemplate != null) {
            if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
                throw ApiExceptions.conflict("发送过于频繁，请 60 秒后再试");
            }
            return;
        }
        var entry = memoryMetaStore.get(key);
        if (entry != null && Instant.now().isBefore(entry.expiresAt())) {
            throw ApiExceptions.conflict("发送过于频繁，请 60 秒后再试");
        }
    }

    private void markSmsSent(String phone) {
        var key = SMS_RATE_PREFIX + phone;
        if (redisTemplate != null) {
            redisTemplate.opsForValue().set(key, "1", SMS_RATE_TTL);
            return;
        }
        memoryMetaStore.put(key, new ExpiringEntry("1", Instant.now().plus(SMS_RATE_TTL)));
    }

    private void store(String captchaId, String value, String type) {
        if (redisTemplate != null) {
            redisTemplate.opsForValue().set(KEY_PREFIX + captchaId, value, TTL);
            redisTemplate.opsForValue().set(META_PREFIX + captchaId, type, TTL);
            return;
        }
        memoryStore.put(captchaId, new ExpiringEntry(value, Instant.now().plus(TTL)));
        memoryMetaStore.put(META_PREFIX + captchaId, new ExpiringEntry(type, Instant.now().plus(TTL)));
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

    private String loadMeta(String captchaId) {
        if (redisTemplate != null) {
            return redisTemplate.opsForValue().get(META_PREFIX + captchaId);
        }
        var entry = memoryMetaStore.get(META_PREFIX + captchaId);
        if (entry == null) {
            return null;
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            memoryMetaStore.remove(META_PREFIX + captchaId);
            return null;
        }
        return entry.value();
    }

    private void delete(String captchaId) {
        if (redisTemplate != null) {
            redisTemplate.delete(KEY_PREFIX + captchaId);
            redisTemplate.delete(META_PREFIX + captchaId);
            return;
        }
        memoryStore.remove(captchaId);
        memoryMetaStore.remove(META_PREFIX + captchaId);
    }

    private static String maskPhone(String phone) {
        var digits = phone.replaceAll("\\D", "");
        if (digits.length() < 7) {
            return phone;
        }
        return digits.substring(0, 3) + "****" + digits.substring(digits.length() - 4);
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

    private static SliderPuzzle drawSliderPuzzle(int targetX, int targetY, int pieceSize, int pad) {
        var background = new BufferedImage(SLIDER_BG_W, SLIDER_BG_H, BufferedImage.TYPE_INT_RGB);
        var bgGraphics = background.createGraphics();
        try {
            enableQuality(bgGraphics);
            paintBackground(bgGraphics, SLIDER_BG_W, SLIDER_BG_H);

            var shape = puzzleShape(targetX, targetY, pieceSize);
            int pieceW = pieceSize + pad * 2;
            int pieceH = pieceSize + pad * 2;
            var piece = new BufferedImage(pieceW, pieceH, BufferedImage.TYPE_INT_ARGB);
            var pieceGraphics = piece.createGraphics();
            try {
                enableQuality(pieceGraphics);
                pieceGraphics.translate(-(targetX - pad), -(targetY - pad));
                pieceGraphics.setClip(shape);
                pieceGraphics.drawImage(background, 0, 0, null);
                pieceGraphics.setClip(null);
                pieceGraphics.setStroke(new BasicStroke(2f));
                pieceGraphics.setColor(new Color(255, 255, 255, 210));
                pieceGraphics.draw(shape);
                pieceGraphics.setStroke(new BasicStroke(1f));
                pieceGraphics.setColor(new Color(15, 23, 42, 90));
                pieceGraphics.draw(shape);
            } finally {
                pieceGraphics.dispose();
            }

            // 缺口：深色阴影 + 内描边，更像真实拼图验证
            bgGraphics.setColor(new Color(15, 23, 42, 120));
            bgGraphics.fill(shape);
            bgGraphics.setColor(new Color(255, 255, 255, 55));
            bgGraphics.setStroke(new BasicStroke(1.5f));
            bgGraphics.draw(shape);
            bgGraphics.setColor(new Color(0, 0, 0, 70));
            bgGraphics.setStroke(new BasicStroke(2.5f));
            bgGraphics.draw(shape);

            return new SliderPuzzle(background, piece);
        } finally {
            bgGraphics.dispose();
        }
    }

    private static void paintBackground(Graphics2D g, int width, int height) {
        var random = ThreadLocalRandom.current();
        // 多层风景渐变，避免单调灰底
        Color skyTop = new Color(56 + random.nextInt(40), 120 + random.nextInt(50), 200 + random.nextInt(40));
        Color skyBottom = new Color(140 + random.nextInt(40), 190 + random.nextInt(30), 230 + random.nextInt(20));
        Color hill = new Color(30 + random.nextInt(40), 110 + random.nextInt(50), 90 + random.nextInt(40));
        Color ground = new Color(40 + random.nextInt(30), 70 + random.nextInt(40), 50 + random.nextInt(30));

        g.setPaint(new java.awt.GradientPaint(0, 0, skyTop, 0, height * 0.55f, skyBottom));
        g.fillRect(0, 0, width, height);

        // 远山
        g.setColor(new Color(hill.getRed(), hill.getGreen(), hill.getBlue(), 160));
        var far = new java.awt.geom.Path2D.Float();
        far.moveTo(0, height * 0.72f);
        for (int x = 0; x <= width; x += 24) {
            float y = height * (0.48f + 0.12f * (float) Math.sin(x * 0.03 + random.nextDouble()));
            far.lineTo(x, y);
        }
        far.lineTo(width, height);
        far.lineTo(0, height);
        far.closePath();
        g.fill(far);

        // 近山
        g.setPaint(new java.awt.GradientPaint(0, height * 0.5f, hill, 0, height, ground));
        var near = new java.awt.geom.Path2D.Float();
        near.moveTo(0, height);
        near.lineTo(0, height * 0.68f);
        for (int x = 0; x <= width; x += 18) {
            float y = height * (0.58f + 0.1f * (float) Math.sin(x * 0.045 + 1.2));
            near.lineTo(x, y);
        }
        near.lineTo(width, height);
        near.closePath();
        g.fill(near);

        // 太阳 / 光斑
        int sunX = 40 + random.nextInt(width - 80);
        int sunY = 20 + random.nextInt(36);
        g.setColor(new Color(255, 240, 180, 90));
        g.fillOval(sunX, sunY, 46, 46);
        g.setColor(new Color(255, 255, 255, 55));
        g.fillOval(sunX + 10, sunY + 10, 26, 26);

        // 噪点纹理，增加“照片感”
        for (int i = 0; i < width * height / 18; i++) {
            int x = random.nextInt(width);
            int y = random.nextInt(height);
            int a = 10 + random.nextInt(28);
            if (random.nextBoolean()) {
                g.setColor(new Color(255, 255, 255, a));
            } else {
                g.setColor(new Color(0, 0, 0, a));
            }
            g.fillRect(x, y, 1, 1);
        }

        // 装饰色块
        for (int i = 0; i < 8; i++) {
            g.setColor(new Color(
                    80 + random.nextInt(120),
                    140 + random.nextInt(80),
                    80 + random.nextInt(100),
                    35 + random.nextInt(40)));
            int size = 16 + random.nextInt(48);
            g.fillOval(random.nextInt(width), random.nextInt(height), size, size);
        }
    }

    private static Area puzzleShape(int x, int y, int size) {
        float r = size * 0.2f;
        var body = new Area(new RoundRectangle2D.Float(x, y, size, size, 4, 4));
        // 右侧凸起
        body.add(new Area(new Ellipse2D.Float(x + size - r * 0.85f, y + size * 0.32f, r * 1.7f, r * 1.7f)));
        // 底部凸起
        body.add(new Area(new Ellipse2D.Float(x + size * 0.32f, y + size - r * 0.85f, r * 1.7f, r * 1.7f)));
        // 左侧凹槽
        body.subtract(new Area(new Ellipse2D.Float(x - r * 0.85f, y + size * 0.32f, r * 1.7f, r * 1.7f)));
        return body;
    }

    private static void enableQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    private static String toDataUrl(BufferedImage image) {
        try {
            var output = new ByteArrayOutputStream();
            if (!ImageIO.write(image, "png", output) || output.size() < 200) {
                throw ApiExceptions.conflict("验证码图片写出失败 size=" + output.size());
            }
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (IOException exception) {
            throw ApiExceptions.conflict("验证码图片生成失败: " + exception.getMessage());
        }
    }

    private record SliderPuzzle(BufferedImage background, BufferedImage piece) {
    }

    private record ExpiringEntry(String value, Instant expiresAt) {
    }
}
