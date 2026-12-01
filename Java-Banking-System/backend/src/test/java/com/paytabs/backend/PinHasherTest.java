package com.paytabs.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PinHasherTest {
    @Test
    void hashesWithSha256AndMatchesOnlyTheCorrectPin() {
        String hash = PinHasher.sha256("1234");
        assertEquals(64, hash.length());
        assertTrue(PinHasher.matches("1234", hash));
        assertFalse(PinHasher.matches("9999", hash));
    }
}
