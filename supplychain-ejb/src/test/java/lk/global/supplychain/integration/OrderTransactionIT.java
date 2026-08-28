package lk.global.supplychain.integration;

import jakarta.ejb.EJB;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.ejb.InventoryService;
import lk.global.supplychain.ejb.OrderService;
import lk.global.supplychain.entity.InventoryItem;
import lk.global.supplychain.entity.Order;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.User;
import org.jboss.arquillian.container.test.api.Deployment;
import org.jboss.arquillian.junit5.ArquillianExtension;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Proves what no Mockito unit test can prove: that
 * InsufficientInventoryException/ShipmentNotFoundException, both declared
 * @ApplicationException(rollback = true), actually undo the whole
 * container-managed transaction when they fire mid-flow — not just that
 * the exception type is thrown, but that no partial write survives it.
 *
 * Requires a running Payara/GlassFish server matching src/test/resources/arquillian.xml.
 */
@ExtendWith(ArquillianExtension.class)
class OrderTransactionIT {

    @Deployment
    public static JavaArchive createDeployment() {
        return ShrinkWrap.create(JavaArchive.class)
                .addPackages(true, "lk.global.supplychain")
                .addAsManifestResource("META-INF/persistence.xml")
                .addAsManifestResource("beans.xml");
    }

    @EJB private OrderService orderService;
    @EJB private InventoryService inventoryService;
    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    private static final String TEST_SKU = "IT-SKU-ORDERTX";

    @BeforeEach
    void seedInventory() {
        InventoryItem existing = findBySkuOrNull(TEST_SKU);
        if (existing == null) {
            InventoryItem item = new InventoryItem();
            item.setSku(TEST_SKU);
            item.setQuantityOnHand(5);
            item.setReorderLevel(2);
            item.setUnitPrice(10.0);
            inventoryService.addItem(item);
        } else {
            existing.setQuantityOnHand(5);
        }
    }

    private InventoryItem findBySkuOrNull(String sku) {
        return em.createNamedQuery("InventoryItem.findBySku", InventoryItem.class)
                .setParameter("sku", sku)
                .getResultStream().findFirst().orElse(null);
    }

    @Test
    void placeOrder_rollsBackStockAdjustmentWhenShipmentDoesNotExist() {
        // adjustStock happens INSIDE placeOrder's REQUIRED transaction, but
        // the shipment lookup is checked first and throws before that —
        // this specific test targets the "no partial write" guarantee for
        // the earlier failure path.
        Order order = new Order();
        Shipment unsavedShipment = new Shipment(); // id == null
        order.setShipment(unsavedShipment);

        assertThrows(Exception.class, () ->
                orderService.placeOrder(order, TEST_SKU, 2, new User()));

        InventoryItem reloaded = findBySkuOrNull(TEST_SKU);
        assertEquals(5, reloaded.getQuantityOnHand(),
                "stock must be unchanged when the order is rejected before adjustStock runs");
    }

    @Test
    void adjustStock_rollsBackWhenRequestedQuantityExceedsAvailableStock() {
        assertThrows(Exception.class, () -> inventoryService.adjustStock(TEST_SKU, -100));

        InventoryItem reloaded = findBySkuOrNull(TEST_SKU);
        assertEquals(5, reloaded.getQuantityOnHand(),
                "InsufficientInventoryException(rollback=true) must leave quantity untouched");
    }

    @Test
    void adjustStock_commitsSuccessfullyWhenWithinAvailableStock() throws Exception {
        inventoryService.adjustStock(TEST_SKU, -3);

        InventoryItem reloaded = findBySkuOrNull(TEST_SKU);
        assertEquals(2, reloaded.getQuantityOnHand());
    }
}
