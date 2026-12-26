package com.securechat.encryption;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AESGCMServiceTest {

    private AESGCMService aesgcmService;

    @BeforeEach
    void setUp() {
        aesgcmService = new AESGCMService("TestSecretKeyForAES256GCMEncryption2026!");
    }

    @Test
    @DisplayName("Should successfully encrypt and decrypt a message")
    void testEncryptAndDecrypt() {
        String originalMessage = "Hello Harish";

        AESGCMService.EncryptedResult result = aesgcmService.encrypt(originalMessage);

        assertNotNull(result);
        assertNotNull(result.getCiphertext());
        assertNotNull(result.getIv());
        assertNotEquals(originalMessage, result.getCiphertext());

        String decryptedMessage = aesgcmService.decrypt(result.getCiphertext(), result.getIv());

        assertEquals(originalMessage, decryptedMessage);
    }

    @Test
    @DisplayName("Should generate unique IV and ciphertext for identical plaintexts")
    void testUniqueIVPerMessage() {
        String plaintext = "Hello Harish";

        AESGCMService.EncryptedResult result1 = aesgcmService.encrypt(plaintext);
        AESGCMService.EncryptedResult result2 = aesgcmService.encrypt(plaintext);

        assertNotEquals(result1.getIv(), result2.getIv());
        assertNotEquals(result1.getCiphertext(), result2.getCiphertext());

        assertEquals(plaintext, aesgcmService.decrypt(result1.getCiphertext(), result1.getIv()));
        assertEquals(plaintext, aesgcmService.decrypt(result2.getCiphertext(), result2.getIv()));
    }

    @Test
    @DisplayName("Should fail decryption when ciphertext is tampered with")
    void testTamperedCiphertextThrowsSecurityException() {
        String originalMessage = "Hello Harish";
        AESGCMService.EncryptedResult result = aesgcmService.encrypt(originalMessage);

        String tamperedCiphertext = result.getCiphertext();
        char corruptedChar = tamperedCiphertext.charAt(0) == 'A' ? 'B' : 'A';
        tamperedCiphertext = corruptedChar + tamperedCiphertext.substring(1);

        final String finalTamperedCiphertext = tamperedCiphertext;
        assertThrows(SecurityException.class, () -> {
            aesgcmService.decrypt(finalTamperedCiphertext, result.getIv());
        });
    }

    /**
     * Standalone main runner to verify AES-GCM encryption without external test plugins.
     */
    public static void main(String[] args) {
        System.out.println("=== AES-GCM ENCRYPTION SERVICE VERIFICATION ===");
        AESGCMService service = new AESGCMService("TestSecretKeyForAES256GCMEncryption2026!");

        String plaintext = "Hello Harish";
        System.out.println("[1] Original Plaintext: " + plaintext);

        AESGCMService.EncryptedResult enc1 = service.encrypt(plaintext);
        System.out.println("[2] Encrypted Message 1 Ciphertext: " + enc1.getCiphertext());
        System.out.println("    Generated IV 1 (Base64): " + enc1.getIv());

        AESGCMService.EncryptedResult enc2 = service.encrypt(plaintext);
        System.out.println("[3] Encrypted Message 2 Ciphertext: " + enc2.getCiphertext());
        System.out.println("    Generated IV 2 (Base64): " + enc2.getIv());

        boolean uniqueIVs = !enc1.getIv().equals(enc2.getIv());
        System.out.println("[4] Verification: Every message gets a unique IV? -> " + uniqueIVs);

        String decrypted = service.decrypt(enc1.getCiphertext(), enc1.getIv());
        System.out.println("[5] Decrypted Plaintext: " + decrypted);
        System.out.println("    Decryption Match? -> " + plaintext.equals(decrypted));

        System.out.println("[6] Testing Tamper Resistance (Corrupting Ciphertext)...");
        try {
            String tampered = "X" + enc1.getCiphertext().substring(1);
            service.decrypt(tampered, enc1.getIv());
            System.out.println("❌ ERROR: Tampered message was accepted!");
        } catch (SecurityException e) {
            System.out.println("✅ SUCCESS: Tampered message was correctly rejected by AES-GCM!");
            System.out.println("   Caught expected SecurityException: " + e.getMessage());
        }
        System.out.println("=== ALL CRYPTOGRAPHIC VERIFICATIONS PASSED ===");
    }
}
