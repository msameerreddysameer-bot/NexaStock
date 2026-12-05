package com.gadgetgalaxy.util;

import com.gadgetgalaxy.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationUtilTest {

    @Test
    void validateNotEmptyAcceptsNonBlankString() {
        assertDoesNotThrow(() -> ValidationUtil.validateNotEmpty("NexaStock", "Name"));
    }

    @Test
    void validateNotEmptyRejectsNullAndBlankStrings() {
        assertThrows(ValidationException.class, () -> ValidationUtil.validateNotEmpty(null, "Name"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateNotEmpty("   ", "Name"));
    }

    @Test
    void validateEmailAcceptsValidEmailAndRejectsInvalid() {
        assertDoesNotThrow(() -> ValidationUtil.validateEmail("user@nexastock.com"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateEmail("invalid-email"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateEmail(""));
    }

    @Test
    void validatePhoneAcceptsValidPhoneAndRejectsInvalid() {
        assertDoesNotThrow(() -> ValidationUtil.validatePhone("+94 11 234 5678"));
        assertDoesNotThrow(() -> ValidationUtil.validatePhone("0771234567"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validatePhone("123"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validatePhone("abc-phone"));
    }

    @Test
    void validatePositiveAndNonNegativeEnforceBounds() {
        assertDoesNotThrow(() -> ValidationUtil.validatePositive(10.5, "Price"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validatePositive(0, "Price"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validatePositive(-1, "Price"));

        assertDoesNotThrow(() -> ValidationUtil.validateNonNegative(0, "Stock"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateNonNegative(-1, "Stock"));
    }

    @Test
    void validatePasswordStrengthRequiresAtLeastSixCharacters() {
        assertDoesNotThrow(() -> ValidationUtil.validatePasswordStrength("secret1"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validatePasswordStrength("12345"));
    }
}
