package com.somirk.platform.core.integration.payment;

import com.somirk.platform.shared.api.ApiExceptions;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.io.ByteArrayOutputStream;
import java.util.Base64;

final class QrCodeSupport {
    private QrCodeSupport() {
    }

    static String toDataUrl(String content) {
        if (content == null || content.isBlank()) {
            return "";
        }
        try {
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 256, 256);
            var output = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            String base64 = Base64.getEncoder().encodeToString(output.toByteArray());
            return "data:image/png;base64," + base64;
        } catch (Exception e) {
            throw ApiExceptions.conflict("二维码生成失败：" + e.getMessage(), e);
        }
    }
}
