package com.gadgetgalaxy.service;

import com.gadgetgalaxy.dao.AuditLogDAO;
import com.gadgetgalaxy.dao.BrandDAO;
import com.gadgetgalaxy.dao.CategoryDAO;
import com.gadgetgalaxy.dao.CustomerDAO;
import com.gadgetgalaxy.dao.InventoryDAO;
import com.gadgetgalaxy.dao.ProductDAO;
import com.gadgetgalaxy.dao.SalesDAO;
import com.gadgetgalaxy.dao.UserDAO;
import com.gadgetgalaxy.model.PaymentMethod;
import com.gadgetgalaxy.model.Sale;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReportServiceTest {

    @Test
    void getSalesSummaryAggregatesCompletedAndCancelledSalesAccurately() throws Exception {
        SalesDAO stubSalesDAO = new SalesDAO() {
            @Override
            public List<Sale> findAll() {
                return List.of(
                        new Sale(1, "INV-1", null, 1, LocalDateTime.now(), 1000.0, PaymentMethod.CASH, "COMPLETED"),
                        new Sale(2, "INV-2", null, 1, LocalDateTime.now(), 500.0, PaymentMethod.CARD, "COMPLETED"),
                        new Sale(3, "INV-3", null, 1, LocalDateTime.now(), 250.0, PaymentMethod.MOBILE, "CANCELLED")
                );
            }
        };

        ReportService service = new ReportService(
                stubSalesDAO,
                new ProductDAO(),
                new InventoryDAO(),
                new UserDAO(),
                new CustomerDAO(),
                new AuditLogDAO(),
                new CategoryDAO(),
                new BrandDAO()
        );

        Map<String, Object> summary = service.getSalesSummary();
        assertEquals(1500.0, (double) summary.get("totalRevenue"), 0.001);
        assertEquals(2, summary.get("completedCount"));
        assertEquals(1, summary.get("cancelledCount"));
        assertEquals(750.0, (double) summary.get("avgOrderValue"), 0.001);
    }
}
