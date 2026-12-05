package com.gadgetgalaxy.service;

import com.gadgetgalaxy.dao.AuditLogDAO;
import com.gadgetgalaxy.dao.InventoryDAO;
import com.gadgetgalaxy.dao.ProductDAO;
import com.gadgetgalaxy.dao.UserDAO;
import com.gadgetgalaxy.exception.ValidationException;
import com.gadgetgalaxy.model.Inventory;
import com.gadgetgalaxy.model.Laptop;
import com.gadgetgalaxy.model.Product;
import com.gadgetgalaxy.model.SalesRepresentative;
import com.gadgetgalaxy.model.Smartphone;
import com.gadgetgalaxy.model.StoreManager;
import com.gadgetgalaxy.model.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductServiceTest {

    private static class StubAuditLogDAO extends AuditLogDAO {
        @Override public boolean insert(Integer userId, String action) { return true; }
    }

    @Test
    void createProductRejectsNonManagerAndDuplicateCode() {
        User salesRep = new SalesRepresentative(2, "Rep", "sales", "h", "s@nexastock.com", "0771111111", null, "ACTIVE");
        User manager  = new StoreManager(1, "Mgr", "admin", "h", "a@nexastock.com", "0772222222", null, "ACTIVE");

        UserDAO stubUserDAO = new UserDAO() {
            @Override public User findById(int id) { return id == 1 ? manager : salesRep; }
        };
        ProductDAO stubProductDAO = new ProductDAO() {
            @Override public Product findByCode(String code) {
                return "DUP-01".equals(code)
                        ? new Smartphone("DUP-01", "Phone", "M1", 1, 1, "", 500.0, 12, null, 1, "Android", 8, 128)
                        : null;
            }
        };

        ProductService service = new ProductService(stubProductDAO, new InventoryDAO(), new StubAuditLogDAO(), stubUserDAO);

        Product phone = new Smartphone("DUP-01", "Phone", "M1", 1, 1, "", 500.0, 12, null, 1, "Android", 8, 128);
        assertThrows(ValidationException.class, () -> service.createProduct(phone, 2));
        assertThrows(ValidationException.class, () -> service.createProduct(phone, 1));
    }

    @Test
    void createProductPersistsProductAndInitializesInventory() throws Exception {
        User manager = new StoreManager(1, "Mgr", "admin", "h", "a@nexastock.com", "0772222222", null, "ACTIVE");
        final boolean[] invCreated = {false};

        UserDAO stubUserDAO = new UserDAO() {
            @Override public User findById(int id) { return manager; }
        };
        ProductDAO stubProductDAO = new ProductDAO() {
            @Override public Product findByCode(String code) { return null; }
            @Override public boolean insert(Product p) {
                p.setProductId(42);
                p.setSpecifications(ProductDAO.serializeSpecs(p));
                return true;
            }
        };
        InventoryDAO stubInvDAO = new InventoryDAO() {
            @Override public boolean insert(Inventory inv) {
                invCreated[0] = (inv.getProductId() == 42 && inv.getQuantityInStock() == 0 && inv.getReorderLevel() == 5);
                return true;
            }
        };

        ProductService service = new ProductService(stubProductDAO, stubInvDAO, new StubAuditLogDAO(), stubUserDAO);
        Laptop laptop = new Laptop("LP-01", "ProBook", "PB14", 2, 3, "", 1450.0, 24, null, 1, "Intel Core i7", 16, 512, 14.0);
        service.createProduct(laptop, 1);

        assertTrue(invCreated[0]);
        assertEquals("Processor: Intel Core i7, RAM: 16GB, Storage: 512GB, Screen: 14.0\"", laptop.getSpecifications());
    }
}
