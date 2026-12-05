package com.gadgetgalaxy.service;

import com.gadgetgalaxy.dao.AuditLogDAO;
import com.gadgetgalaxy.dao.CustomerDAO;
import com.gadgetgalaxy.dao.ProductDAO;
import com.gadgetgalaxy.dao.SalesDAO;
import com.gadgetgalaxy.dao.UserDAO;
import com.gadgetgalaxy.exception.InsufficientStockException;
import com.gadgetgalaxy.exception.ValidationException;
import com.gadgetgalaxy.model.PaymentMethod;
import com.gadgetgalaxy.model.Sale;
import com.gadgetgalaxy.model.SaleItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SalesServiceTest {

    @Test
    void processCheckoutPropagatesInsufficientStockException() {
        SalesDAO stubSalesDAO = new SalesDAO() {
            @Override
            public String generateNextInvoiceNo() {
                return "INV-TEST-0002";
            }

            @Override
            public boolean processSaleTransaction(Sale sale, List<SaleItem> items) throws InsufficientStockException {
                throw new InsufficientStockException("Insufficient stock for product ID 1", 2, 5);
            }
        };

        SalesService salesService = new SalesService(
                stubSalesDAO,
                new CustomerDAO(),
                new ProductDAO(),
                new UserDAO(),
                new AuditLogDAO()
        );

        List<SaleItem> items = List.of(new SaleItem(0, 1, 5, 199.99));

        InsufficientStockException ex = assertThrows(
                InsufficientStockException.class,
                () -> salesService.processCheckout(null, items, PaymentMethod.CASH, 1)
        );
        assertEquals(2, ex.getAvailableStock());
        assertEquals(5, ex.getRequestedQty());
    }

    @Test
    void processCheckoutRejectsEmptyCartAndNullPaymentMethod() {
        SalesService salesService = new SalesService(
                new SalesDAO(),
                new CustomerDAO(),
                new ProductDAO(),
                new UserDAO(),
                new AuditLogDAO()
        );

        assertThrows(
                ValidationException.class,
                () -> salesService.processCheckout(null, List.of(), PaymentMethod.MOBILE, 1)
        );

        List<SaleItem> items = List.of(new SaleItem(0, 1, 1, 99.99));
        assertThrows(
                ValidationException.class,
                () -> salesService.processCheckout(null, items, null, 1)
        );
    }
}
