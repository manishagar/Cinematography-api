package com.cinematography.adminapi.cinematography.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.nio.ByteBuffer;

/** Versioned AES-GCM envelope bound to the owning account. */
@Service
public class MfaSecretCipher {
    private final String configuredKey;
    private final SecureRandom random = new SecureRandom();
    public MfaSecretCipher(@Value("${app.mfa.encryption-key:}") String configuredKey) {
        this.configuredKey = configuredKey;
    }
    private SecretKeySpec key() {
        byte[] raw = Base64.getDecoder().decode(configuredKey);
        if (raw.length != 32) throw new IllegalStateException("MFA encryption key unavailable");
        return new SecretKeySpec(raw, "AES");
    }
    public byte[] generateSecret() { byte[] secret = new byte[20]; random.nextBytes(secret); return secret; }
    public String encrypt(long userId, byte[] secret) {
        if (userId <= 0 || secret == null || secret.length != 20) throw new IllegalArgumentException();
        byte[] nonce = new byte[12]; random.nextBytes(nonce);
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(128, nonce));
            c.updateAAD(ByteBuffer.allocate(8).putLong(userId).array());
            byte[] encrypted = c.doFinal(secret);
            return "v1:" + Base64.getEncoder().encodeToString(ByteBuffer.allocate(12+encrypted.length).put(nonce).put(encrypted).array());
        } catch (GeneralSecurityException e) { throw new IllegalStateException("MFA encryption failed", e); }
    }
    public byte[] decrypt(long userId, String envelope) {
        if (userId <= 0 || envelope == null || !envelope.startsWith("v1:")) throw new IllegalArgumentException("Unsupported MFA envelope");
        byte[] raw = Base64.getDecoder().decode(envelope.substring(3));
        if (raw.length != 48) throw new IllegalArgumentException("Invalid MFA envelope");
        ByteBuffer b = ByteBuffer.wrap(raw); byte[] nonce = new byte[12], encrypted = new byte[36]; b.get(nonce).get(encrypted);
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, nonce));
            c.updateAAD(ByteBuffer.allocate(8).putLong(userId).array());
            return c.doFinal(encrypted);
        } catch (GeneralSecurityException e) { throw new IllegalStateException("MFA decryption failed", e); }
    }
}
