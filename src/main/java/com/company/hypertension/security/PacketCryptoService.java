package com.company.hypertension.security;

import com.company.hypertension.common.PacketEnvelope;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.MGF1ParameterSpec;
import java.util.Base64;

@Component
public class PacketCryptoService {

    private static final String AES_ALGORITHM = "AES";
    private static final String AES_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String RSA_TRANSFORMATION = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";
    private static final OAEPParameterSpec RSA_OAEP_SHA256 = new OAEPParameterSpec(
            "SHA-256",
            "MGF1",
            MGF1ParameterSpec.SHA256,
            PSource.PSpecified.DEFAULT
    );
    private static final int GCM_TAG_BITS = 128;
    private static final int NONCE_BYTES = 12;
    private static final long ALLOWED_TIMESTAMP_SKEW_MILLIS = 5 * 60 * 1000L;

    private final ObjectMapper objectMapper;

    private PrivateKey privateKey;
    private String publicKeyPem;

    public PacketCryptoService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        try {
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
            keyPairGenerator.initialize(2048);
            KeyPair keyPair = keyPairGenerator.generateKeyPair();
            this.privateKey = keyPair.getPrivate();
            this.publicKeyPem = toPem((RSAPublicKey) keyPair.getPublic());
        } catch (Exception ex) {
            throw new IllegalStateException("初始化报文加密密钥失败", ex);
        }
    }

    public String getPublicKeyPem() {
        return publicKeyPem;
    }

    public String decryptSessionKey(String encryptedSessionKey) {
        try {
            Cipher cipher = Cipher.getInstance(RSA_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, privateKey, RSA_OAEP_SHA256);
            byte[] plain = cipher.doFinal(Base64.getDecoder().decode(encryptedSessionKey));
            return Base64.getEncoder().encodeToString(plain);
        } catch (Exception ex) {
            throw new IllegalArgumentException("会话密钥解密失败", ex);
        }
    }

    public byte[] decryptPayload(PacketEnvelope envelope, String sessionKeyBase64) {
        validateEnvelope(envelope);
        try {
            byte[] key = Base64.getDecoder().decode(sessionKeyBase64);
            byte[] nonce = Base64.getDecoder().decode(envelope.getNonce());
            byte[] ciphertext = Base64.getDecoder().decode(envelope.getCiphertext());
            byte[] tag = Base64.getDecoder().decode(envelope.getTag());
            byte[] cipherBytes = merge(ciphertext, tag);

            Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, AES_ALGORITHM), new GCMParameterSpec(GCM_TAG_BITS, nonce));
            return cipher.doFinal(cipherBytes);
        } catch (Exception ex) {
            throw new IllegalArgumentException("请求报文解密失败", ex);
        }
    }

    public PacketEnvelope encryptPayload(Object payload, String sessionKeyBase64) {
        try {
            byte[] plainBytes = objectMapper.writeValueAsBytes(payload);
            byte[] key = Base64.getDecoder().decode(sessionKeyBase64);
            byte[] nonce = new byte[NONCE_BYTES];
            new SecureRandom().nextBytes(nonce);

            Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, AES_ALGORITHM), new GCMParameterSpec(GCM_TAG_BITS, nonce));
            byte[] encrypted = cipher.doFinal(plainBytes);
            int ciphertextLength = encrypted.length - (GCM_TAG_BITS / 8);
            byte[] ciphertext = java.util.Arrays.copyOfRange(encrypted, 0, ciphertextLength);
            byte[] tag = java.util.Arrays.copyOfRange(encrypted, ciphertextLength, encrypted.length);

            PacketEnvelope envelope = new PacketEnvelope();
            envelope.setEncrypted(true);
            envelope.setAlg("AES-256-GCM");
            envelope.setNonce(Base64.getEncoder().encodeToString(nonce));
            envelope.setCiphertext(Base64.getEncoder().encodeToString(ciphertext));
            envelope.setTag(Base64.getEncoder().encodeToString(tag));
            envelope.setTimestamp(System.currentTimeMillis());
            return envelope;
        } catch (Exception ex) {
            throw new IllegalStateException("响应报文加密失败", ex);
        }
    }

    private void validateEnvelope(PacketEnvelope envelope) {
        if (envelope == null || !envelope.isEncrypted()) {
            throw new IllegalArgumentException("缺少加密信封");
        }
        if (isBlank(envelope.getNonce()) || isBlank(envelope.getCiphertext()) || isBlank(envelope.getTag())) {
            throw new IllegalArgumentException("密文结构不完整");
        }
        if (envelope.getTimestamp() == null) {
            throw new IllegalArgumentException("缺少时间戳");
        }
        long now = System.currentTimeMillis();
        if (Math.abs(now - envelope.getTimestamp()) > ALLOWED_TIMESTAMP_SKEW_MILLIS) {
            throw new IllegalArgumentException("请求时间戳异常");
        }
    }

    private String toPem(RSAPublicKey publicKey) {
        String base64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.UTF_8))
                .encodeToString(publicKey.getEncoded());
        return "-----BEGIN PUBLIC KEY-----\n" + base64 + "\n-----END PUBLIC KEY-----";
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private byte[] merge(byte[] left, byte[] right) {
        byte[] merged = new byte[left.length + right.length];
        System.arraycopy(left, 0, merged, 0, left.length);
        System.arraycopy(right, 0, merged, left.length, right.length);
        return merged;
    }
}
