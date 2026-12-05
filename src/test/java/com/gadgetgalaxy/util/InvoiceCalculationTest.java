package com.gadgetgalaxy.util;

import com.gadgetgalaxy.model.PaymentMethod;
import com.gadgetgalaxy.model.Sale;
import com.gadgetgalaxy.model.SaleItem;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoiceCalculationTest {

    @Test
    void saleItemCalculatesSubtotalAndUpdatesOnQuantityOrPriceChange() {
        SaleItem item = new SaleItem(0, 1, 2, 150.00);
        assertEquals(300.00, item.getSubtotal(), 0.001);

        item.setQuantity(3);
        assertEquals(450.00, item.getSubtotal(), 0.001);

        item.setUnitPrice(200.00);
        assertEquals(600.00, item.getSubtotal(), 0.001);
    }

    @Test
    void invoiceTotalMatchesSumOfSaleItemSubtotals() throws IOException {
        List<SaleItem> items = List.of(
                new SaleItem(1, 1, 1, 1199.99),
                new SaleItem(1, 2, 2, 249.99)
        );
        double expectedTotal = items.stream().mapToDouble(SaleItem::getSubtotal).sum();
        assertEquals(1699.97, expectedTotal, 0.001);

        String invoiceNo = "INV-TEST-0001";
        Sale sale = new Sale(invoiceNo, null, 1, expectedTotal, PaymentMethod.CARD, "COMPLETED");
        Path generatedFile = Path.of("invoices", "INV_TEST_0001.txt");

        try {
            String invoiceText = InvoiceGenerator.generateInvoice(
                    sale,
                    items,
                    null,
                    null,
                    Map.of(1, "Smartphone", 2, "Smartwatch")
            );
            assertTrue(invoiceText.contains("LKR 1699.97"));
            assertTrue(invoiceText.contains("CARD"));
        } finally {
            Files.deleteIfExists(generatedFile);
        }
    }
}
