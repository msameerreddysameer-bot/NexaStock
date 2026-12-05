package com.gadgetgalaxy.service;

import com.gadgetgalaxy.dao.AuditLogDAO;
import com.gadgetgalaxy.dao.InventoryDAO;
import com.gadgetgalaxy.dao.ProductDAO;
import com.gadgetgalaxy.dao.UserDAO;
import com.gadgetgalaxy.exception.ValidationException;
import com.gadgetgalaxy.model.Inventory;
import com.gadgetgalaxy.model.Product;
import com.gadgetgalaxy.model.SalesRepresentative;
import com.gadgetgalaxy.model.Smartphone;
import com.gadgetgalaxy.model.StoreManager;
import com.gadgetgalaxy.model.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InventoryServiceTest {

    @Test
    void addStockUpdatesQuantityAndRejectsNonPositiveInput() throws Exception {
        Inventory existing = new Inventory(10, 5, 12, 5, null);
        InventoryDAO stubInvDAO = new InventoryDAO() {
            @Override public Inventory findByProductId(int productId) { return existing; }
            @Override public boolean update(Inventory inv) { return true; }
        };
        ProductDAO stubProdDAO = new ProductDAO() {
            @Override public Product findById(int id) {
                return new Smartphone("SM-1", "Phone", "M1", 1, 1, "", 500.0, 12, null, 1, "Android", 8, 128);
            }
        };
        AuditLogDAO stubAudit = new AuditLogDAO() {
            @Override public boolean insert(Integer userId, String action) { return true; }
        };

        InventoryService service = new InventoryService(stubInvDAO, stubProdDAO, stubAudit, new UserDAO());
        assertThrows(ValidationException.class, () -> service.addStock(5, 0, 1));

        service.addStock(5, 8, 1);
        assertEquals(20, existing.getQuantityInStock());
    }

    @Test
    void updateReorderLevelEnforcesManagerRoleAndNonNegativeValue() throws Exception {
        User salesRep = new SalesRepresentative(2, "Rep", "sales", "h", "s@nexastock.com", "0771111111", null, "ACTIVE");
        User manager  = new StoreManager(1, "Mgr", "admin", "h", "a@nexastock.com", "0772222222", null, "ACTIVE");
        Inventory existing = new Inventory(10, 5, 12, 5, null);

        UserDAO stubUserDAO = new UserDAO() {
            @Override public User findById(int id) { return id == 1 ? manager : salesRep; }
        };
        InventoryDAO stubInvDAO = new InventoryDAO() {
            @Override public Inventory findByProductId(int productId) { return existing; }
            @Override public boolean update(Inventory inv) { return true; }
        };
        ProductDAO stubProdDAO = new ProductDAO() {
            @Override public Product findById(int id) { return null; }
        };
        AuditLogDAO stubAudit = new AuditLogDAO() {
            @Override public boolean insert(Integer userId, String action) { return true; }
        };

        InventoryService service = new InventoryService(stubInvDAO, stubProdDAO, stubAudit, stubUserDAO);

        assertThrows(ValidationException.class, () -> service.updateReorderLevel(5, 8, 2));
        assertThrows(ValidationException.class, () -> service.updateReorderLevel(5, -1, 1));

        service.updateReorderLevel(5, 10, 1);
        assertEquals(10, existing.getReorderLevel());
    }
}
