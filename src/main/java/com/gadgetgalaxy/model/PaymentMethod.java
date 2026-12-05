package com.gadgetgalaxy.model;

/**
 * Supported payment methods for sales transactions.
 */
public enum PaymentMethod {
    CASH,
    CARD,
    MOBILE;

    /**
     * Parses a payment method string (case-insensitive) into a {@link PaymentMethod}.
     *
     * @param value raw payment method string
     * @return matching {@link PaymentMethod}
     * @throws IllegalArgumentException if value is null, blank, or not recognized
     */
    public static PaymentMethod fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Payment method cannot be empty.");
        }
        return PaymentMethod.valueOf(value.trim().toUpperCase());
    }
}
