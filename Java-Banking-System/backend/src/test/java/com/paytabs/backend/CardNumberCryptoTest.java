package com.paytabs.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CardNumberCryptoTest {
    private static final String TEST_AES_KEY = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
    private static final String TEST_HMAC_KEY = "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB=";

    private final CardNumberCrypto crypto = new CardNumberCrypto(TEST_AES_KEY, TEST_HMAC_KEY);

    @Test
    void encryptsCardNumberAndCanDecryptIt() {
        String cardNumber = "4123456789012345";

        String encrypted = crypto.encrypt(cardNumber);

        assertNotEquals(cardNumber, encrypted);
        assertEquals(cardNumber, crypto.decrypt(encrypted));
    }

    @Test
    void usesFreshNonceForEachEncryption() {
        String cardNumber = "4123456789012345";

        String firstCiphertext = crypto.encrypt(cardNumber);
        String secondCiphertext = crypto.encrypt(cardNumber);

        assertNotEquals(firstCiphertext, secondCiphertext);
        assertEquals(cardNumber, crypto.decrypt(firstCiphertext));
        assertEquals(cardNumber, crypto.decrypt(secondCiphertext));
    }

    @Test
    void createsStableKeyedFingerprintAndMasksCardNumber() {
        String cardNumber = "4123456789012345";

        assertEquals(crypto.fingerprint(cardNumber), crypto.fingerprint(cardNumber));
        assertNotEquals(cardNumber, crypto.fingerprint(cardNumber));
        assertTrue(crypto.fingerprint(cardNumber).matches("[0-9a-f]{64}"));
        assertEquals("**** **** **** 2345", crypto.mask(cardNumber));
    }
}
