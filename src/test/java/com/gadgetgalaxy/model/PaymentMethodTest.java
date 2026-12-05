package com.gadgetgalaxy.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentMethodTest {

    @Test
    void fromStringParsesCaseInsensitiveAndTrimmedValues() {
        assertEquals(PaymentMethod.CASH, PaymentMethod.fromString("cash"));
        assertEquals(PaymentMethod.CARD, PaymentMethod.fromString(" CARD "));
        assertEquals(PaymentMethod.MOBILE, PaymentMethod.fromString("Mobile"));
    }

    @Test
    void fromStringRejectsEmptyAndUnknownValues() {
        assertThrows(IllegalArgumentException.class, () -> PaymentMethod.fromString(null));
        assertThrows(IllegalArgumentException.class, () -> PaymentMethod.fromString("   "));
        assertThrows(IllegalArgumentException.class, () -> PaymentMethod.fromString("CRYPTO"));
    }
}
