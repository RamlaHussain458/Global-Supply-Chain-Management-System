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
import lk.global.supplychain.exception.InsufficientInventoryException;
import org.jboss.arquillian.container.test.api.Deployment;
import org.jboss.arquillian.junit5.ArquillianExtension;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;


@Tag("integration")
@ExtendWith(ArquillianExtension.class)
class OrderTransactionIT {

    @Deployment
    public static JavaArchive createDeployment() {
        return TestDeployments.supplyChainEjbArchive();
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
            int delta = 5 - existing.getQuantityOnHand();
            if (delta != 0){
                try {
                    inventoryService.adjustStock(TEST_SKU,delta);
                } catch (InsufficientInventoryException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    private InventoryItem findBySkuOrNull(String sku) {
        return em.createNamedQuery("InventoryItem.findBySku", InventoryItem.class)
                .setParameter("sku", sku)
                .getResultStream().findFirst().orElse(null);
    }

    @Test
    void placeOrder_rollsBackStockAdjustmentWhenShipmentDoesNotExist() {

        Order order = new Order();
        Shipment unsavedShipment = new Shipment(); //id == null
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
