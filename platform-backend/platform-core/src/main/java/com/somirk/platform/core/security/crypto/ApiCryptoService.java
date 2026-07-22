package com.somirk.platform.core.security.crypto;

import com.somirk.platform.shared.api.ApiExceptions;

import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import java.util.Base64;
import java.util.Map;

@Service
public class ApiCryptoService {
    private static final OAEPParameterSpec RSA_OAEP_SHA256 = new OAEPParameterSpec(
            "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT);

    private final ConfigJsonReader configReader;

    public ApiCryptoService(ConfigJsonReader configReader) {
        this.configReader = configReader;
    }

    public boolean encryptEnabled() {
        return configReader.bool("security", "encryptEnabled", false) || globalScope();
    }

    public boolean globalScope() {
        return "global".equalsIgnoreCase(configReader.text("security", "encryptScope", "partial"));
    }

    public String publicKeyBase64() {
        return configReader.text("security", "encryptPublicKey", "");
    }

    public String privateKeyBase64() {
        return configReader.text("security", "encryptPrivateKey", "");
    }

    public String aesKeyBase64() {
        return configReader.text("security", "encryptAesKey", "");
    }

    /** 全局加密使用的共享 AES 密钥（避免每请求 RSA 协商） */
    public byte[] sharedAesKeyOrNull() {
        String key = aesKeyBase64();
        if (key == null || key.isBlank()) {
            return null;
        }
        return Base64.getDecoder().decode(cleanPem(key));
    }

    public static String generateAesKeyBase64() {
        byte[] key = new byte[16];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    public boolean hasKeys() {
        return !publicKeyBase64().isBlank() && !privateKeyBase64().isBlank();
    }

    public Map<String, String> encryptPayload(String plainJson) {
        try {
            byte[] aesKey = randomAesKey();
            byte[] iv = randomIv();
            byte[] cipherBytes = aesGcmEncrypt(aesKey, iv, plainJson.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            String data = Base64.getEncoder().encodeToString(concat(iv, cipherBytes));
            String key = Base64.getEncoder().encodeToString(rsaEncrypt(aesKey, loadPublicKey(publicKeyBase64())));
            return Map.of("key", key, "data", data);
        } catch (Exception e) {
            throw ApiExceptions.internal("响应加密失败：" + e.getMessage(), e);
        }
    }

    public String decryptPayload(String encryptedKey, String encryptedData) {
        try {
            byte[] aesKey = rsaDecrypt(Base64.getDecoder().decode(encryptedKey), loadPrivateKey(privateKeyBase64()));
            return decryptAesBase64(aesKey, encryptedData);
        } catch (Exception e) {
            throw ApiExceptions.badRequest("请求解密失败：" + e.getMessage(), e);
        }
    }

    /** 解密请求头 X-Crypto-Key 中的会话 AES 密钥 */
    public byte[] unwrapSessionAesKey(String rsaCipherBase64) {
        if (rsaCipherBase64 == null || rsaCipherBase64.isBlank()) {
            return null;
        }
        try {
            return rsaDecrypt(Base64.getDecoder().decode(rsaCipherBase64.trim()), loadPrivateKey(privateKeyBase64()));
        } catch (Exception e) {
            throw ApiExceptions.badRequest("会话密钥解密失败：" + e.getMessage(), e);
        }
    }

    public String encryptAesBase64(byte[] aesKey, byte[] plain) {
        try {
            byte[] iv = randomIv();
            byte[] cipherBytes = aesGcmEncrypt(aesKey, iv, plain);
            return Base64.getEncoder().encodeToString(concat(iv, cipherBytes));
        } catch (Exception e) {
            throw ApiExceptions.internal("AES 加密失败：" + e.getMessage(), e);
        }
    }

    public String decryptAesBase64(byte[] aesKey, String base64Cipher) {
        try {
            byte[] all = Base64.getDecoder().decode(base64Cipher);
            byte[] iv = new byte[12];
            byte[] cipher = new byte[all.length - 12];
            System.arraycopy(all, 0, iv, 0, 12);
            System.arraycopy(all, 12, cipher, 0, cipher.length);
            byte[] plain = aesGcmDecrypt(aesKey, iv, cipher);
            return new String(plain, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw ApiExceptions.badRequest("AES 解密失败：" + e.getMessage(), e);
        }
    }

    private static byte[] randomAesKey() throws Exception {
        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(128);
        SecretKey key = generator.generateKey();
        return key.getEncoded();
    }

    private static byte[] randomIv() {
        byte[] iv = new byte[12];
        new java.security.SecureRandom().nextBytes(iv);
        return iv;
    }

    private static byte[] aesGcmEncrypt(byte[] key, byte[] iv, byte[] plain) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
        return cipher.doFinal(plain);
    }

    private static byte[] aesGcmDecrypt(byte[] key, byte[] iv, byte[] cipherBytes) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
        return cipher.doFinal(cipherBytes);
    }

    private static byte[] rsaEncrypt(byte[] data, PublicKey key) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, RSA_OAEP_SHA256);
        return cipher.doFinal(data);
    }

    private static byte[] rsaDecrypt(byte[] data, PrivateKey key) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, RSA_OAEP_SHA256);
        return cipher.doFinal(data);
    }

    private static PublicKey loadPublicKey(String base64) throws Exception {
        byte[] bytes = Base64.getDecoder().decode(cleanPem(base64));
        return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(bytes));
    }

    private static PrivateKey loadPrivateKey(String base64) throws Exception {
        byte[] bytes = Base64.getDecoder().decode(cleanPem(base64));
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(bytes));
    }

    private static String cleanPem(String value) {
        return value == null ? "" : value
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] out = new byte[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }
}
