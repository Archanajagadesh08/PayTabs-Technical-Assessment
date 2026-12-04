
package com.paytabs.backend;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Protects card numbers at rest and creates a keyed, non-reversible lookup value.
 * AES-GCM uses a fresh nonce for every encryption; HMAC-SHA256 supports stable lookups.
 */
@Component
public final class CardNumberCrypto {
    private static final int AES_KEY_BYTES = 32;
    private static final int GCM_NONCE_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;

    private final SecretKeySpec encryptionKey;
    private final SecretKeySpec lookupKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public CardNumberCrypto(
            @Value("${CARD_ENCRYPTION_KEY:}") String encryptionKeyBase64,
            @Value("${CARD_LOOKUP_KEY:}") String lookupKeyBase64) {
        this.encryptionKey = decodeKey(encryptionKeyBase64, "CARD_ENCRYPTION_KEY", "AES");
        this.lookupKey = decodeKey(lookupKeyBase64, "CARD_LOOKUP_KEY", "HmacSHA256");
    }

    /** Encrypts a card number using AES-256-GCM and stores nonce + ciphertext together. */
    public String encrypt(String cardNumber) {
        requireCardNumber(cardNumber);
        try {
            // Generate a unique nonce for each encryption operation.
            byte[] nonce = new byte[GCM_NONCE_BYTES];
            secureRandom.nextBytes(nonce);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(GCM_TAG_BITS, nonce));
            byte[] ciphertext = cipher.doFinal(cardNumber.getBytes(StandardCharsets.UTF_8));

            // Store the nonce with the ciphertext so it can be recovered during decryption.
            ByteBuffer payload = ByteBuffer.allocate(nonce.length + ciphertext.length);
            payload.put(nonce);
            payload.put(ciphertext);
            return Base64.getEncoder().encodeToString(payload.array());
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to encrypt card number", exception);
        }
    }

    /** Decrypts the nonce-prefixed AES-GCM payload. */
    public String decrypt(String encryptedCardNumber) {
        if (encryptedCardNumber == null || encryptedCardNumber.isBlank()) {
            throw new IllegalArgumentException("Encrypted card number is required");
        }
        try {
            byte[] payload = Base64.getDecoder().decode(encryptedCardNumber);
            if (payload.length <= GCM_NONCE_BYTES + 16) {
                throw new IllegalArgumentException("Encrypted card number payload is invalid");
            }

            ByteBuffer buffer = ByteBuffer.wrap(payload);
            byte[] nonce = new byte[GCM_NONCE_BYTES];
            buffer.get(nonce);
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);

            // AES-GCM verifies the authentication tag before returning the plaintext.
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey, new GCMParameterSpec(GCM_TAG_BITS, nonce));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException exception) {
            throw new IllegalStateException("Unable to decrypt card number; verify the encryption key and stored data", exception);
        }
    }

    /** Returns a stable HMAC fingerprint for database lookups without storing the card number. */
    public String fingerprint(String cardNumber) {
        requireCardNumber(cardNumber);
        try {
            // HMAC provides a consistent lookup value without exposing the original card number.
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(lookupKey);
            return HexFormat.of().formatHex(mac.doFinal(cardNumber.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to fingerprint card number", exception);
        }
    }

    /** Masks the PAN for API and transaction-ledger display. */
    public String mask(String cardNumber) {
        if (cardNumber == null || cardNumber.isBlank()) {
            return "unknown";
        }
        String normalized = cardNumber.replaceAll("\\s", "");
        String lastFour = normalized.length() <= 4
                ? normalized
                : normalized.substring(normalized.length() - 4);

        // Only the last four digits are exposed in API and ledger responses.
        return "**** **** **** " + lastFour;
    }

    private static SecretKeySpec decodeKey(String base64Key, String variableName, String algorithm) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new IllegalStateException(variableName + " environment variable is required");
        }
        try {
            byte[] keyBytes = Base64.getDecoder().decode(base64Key);

            // Both encryption and lookup keys must contain exactly 256 bits.
            if (keyBytes.length != AES_KEY_BYTES) {
                throw new IllegalStateException(variableName + " must decode to exactly 32 bytes");
            }
            return new SecretKeySpec(keyBytes, algorithm);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(variableName + " must contain a valid Base64-encoded 32-byte key", exception);
        }
    }

    private static void requireCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.isBlank()) {
            throw new IllegalArgumentException("Card number is required");
        }
    }
}
