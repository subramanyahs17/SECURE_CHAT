package com.securechat.encryption;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Service providing AES-GCM (Galois/Counter Mode) authenticated encryption & decryption.
 * Uses AES/GCM/NoPadding with 128-bit authentication tags and unique 12-byte IVs generated
 * via SecureRandom for every individual message.
 */
@Service
public class AESGCMService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int IV_LENGTH_BYTES = 12; // Standard 96-bit IV for GCM

    private final SecretKey secretKey;
    private final SecureRandom secureRandom;

    public AESGCMService(@Value("${securechat.encryption.secret-key}") String rawKey) {
        try {
            // Derive a 256-bit (32-byte) key using SHA-256 hash of the configured key string
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = digest.digest(rawKey.getBytes(StandardCharsets.UTF_8));
            this.secretKey = new SecretKeySpec(keyBytes, "AES");
            this.secureRandom = new SecureRandom();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize AESGCMService key derivation", e);
        }
    }

    /**
     * Payload object containing Base64 encoded ciphertext and Base64 encoded IV.
     */
    public static class EncryptedResult {
        private final String ciphertext;
        private final String iv;

        public EncryptedResult(String ciphertext, String iv) {
            this.ciphertext = ciphertext;
            this.iv = iv;
        }

        public String getCiphertext() {
            return ciphertext;
        }

        public String getIv() {
            return iv;
        }
    }

    /**
     * Encrypts plaintext string using AES-GCM with a unique 12-byte random IV.
     *
     * @param plaintext Original message text
     * @return EncryptedResult containing Base64 ciphertext and Base64 IV
     */
    public EncryptedResult encrypt(String plaintext) {
        if (plaintext == null) {
            throw new IllegalArgumentException("Plaintext message cannot be null");
        }
        try {
            // 1. Generate unique 12-byte random IV for this message
            byte[] iv = new byte[IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            // 2. Initialize Cipher in GCM mode
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec);

            // 3. Encrypt plaintext and generate 128-bit authentication tag
            byte[] cipherBytes = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            // 4. Encode to Base64 strings for storage and transmission
            String ciphertextBase64 = Base64.getEncoder().encodeToString(cipherBytes);
            String ivBase64 = Base64.getEncoder().encodeToString(iv);

            return new EncryptedResult(ciphertextBase64, ivBase64);
        } catch (Exception e) {
            throw new SecurityException("Encryption error occurred", e);
        }
    }

    /**
     * Decrypts Base64 ciphertext using Base64 IV with AES-GCM.
     * Authenticates the ciphertext tag before returning the decrypted message.
     *
     * @param ciphertextBase64 Base64 encoded encrypted message
     * @param ivBase64 Base64 encoded initialization vector
     * @return Decrypted original plaintext string
     */
    public String decrypt(String ciphertextBase64, String ivBase64) {
        if (ciphertextBase64 == null || ivBase64 == null) {
            throw new IllegalArgumentException("Ciphertext and IV cannot be null");
        }
        try {
            // 1. Decode Base64 strings
            byte[] cipherBytes = Base64.getDecoder().decode(ciphertextBase64);
            byte[] iv = Base64.getDecoder().decode(ivBase64);

            // 2. Initialize Cipher in GCM Decrypt mode
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec);

            // 3. Decrypt and verify authentication tag (throws exception if tampered)
            byte[] plainBytes = cipher.doFinal(cipherBytes);

            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new SecurityException("Decryption or message authentication failed. Data may be tampered with.", e);
        }
    }
}
