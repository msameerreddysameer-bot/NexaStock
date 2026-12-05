package com.gadgetgalaxy.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryTest {

    @Test
    void isLowStockReturnsTrueWhenStockIsBelowReorderLevel() {
        Inventory inventory = new Inventory(1, 3, 5);
        assertTrue(inventory.isLowStock());
    }

    @Test
    void isLowStockReturnsTrueWhenStockEqualsReorderLevel() {
        Inventory inventory = new Inventory(1, 5, 5);
        assertTrue(inventory.isLowStock());
    }

    @Test
    void isLowStockReturnsFalseWhenStockExceedsReorderLevel() {
        Inventory inventory = new Inventory(1, 12, 5);
        assertFalse(inventory.isLowStock());
    }
}
