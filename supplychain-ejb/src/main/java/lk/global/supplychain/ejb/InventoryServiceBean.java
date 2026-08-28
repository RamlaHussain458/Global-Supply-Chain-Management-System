package lk.global.supplychain.ejb;


import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.Alert;
import lk.global.supplychain.entity.InventoryItem;
import lk.global.supplychain.exception.InsufficientInventoryException;

import java.util.List;


@Stateless
public class InventoryServiceBean implements InventoryService {

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public InventoryItem addItem(InventoryItem item) {
        em.persist(item);
        return item;
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void adjustStock(String sku, int delta) throws InsufficientInventoryException {
        InventoryItem item =  em.createNamedQuery("InventoryItem.findBySku", InventoryItem.class)
                .setParameter("sku", sku)
                .getSingleResult();

        int newQty = item.getQuantityOnHand() + delta;

        if (newQty < 0){
            throw new InsufficientInventoryException(
                    "Insufficient stock for SKU "+ sku +": requested" +(-delta) + ", available " + item.getQuantityOnHand());
        }

        item.setQuantityOnHand(newQty);

        // was missing entirely — LOW_INVENTORY alerts were created once and
        // then NEVER cleared, even after restocking: Alert.resolved had no
        // path to ever become true. That also meant the dedup guard in
        // InventoryLowStockTimerBean ("skip if already alerted") stayed
        // permanently true, so a second dip below reorder level after a
        // restock wouldn't even raise a fresh alert. Resolve on restock.
        if (newQty >= item.getReorderLevel()) {
            List<Alert> openAlerts = em.createNamedQuery("Alert.findUnresolvedFor", Alert.class)
                    .setParameter("entityType", "InventoryItem")
                    .setParameter("entityId", item.getId())
                    .getResultList();
            for (Alert alert : openAlerts) {
                alert.setResolved(true);
            }
        }
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<InventoryItem> findLowStock() {
        return em.createNamedQuery("InventoryItem.findLowStock", InventoryItem.class)
                .getResultList();

    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<InventoryItem> listAll() {
        return em.createNamedQuery("InventoryItem.findAll", InventoryItem.class)
                .getResultList();
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void updatePrice(String sku, double newUnitPrice) {
        InventoryItem item = em.createNamedQuery("InventoryItem.findBySku", InventoryItem.class)
                .setParameter("sku", sku)
                .getSingleResult();
        item.setUnitPrice(newUnitPrice);
    }
}