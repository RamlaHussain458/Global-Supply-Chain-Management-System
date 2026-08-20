package lk.global.supplychain.timer;

import jakarta.ejb.Schedule;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.Alert;
import lk.global.supplychain.entity.InventoryItem;
import lk.global.supplychain.interceptor.Audited;

import java.util.List;

@Stateless
public class InventoryLowStockTimerBean {

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @Audited
    @Schedule(hour = "*", minute = "0", info = "InventoryLowStockScan", persistent = true)
    public void scanLowStock() {
        List<InventoryItem> lowStock = em.createNamedQuery("InventoryItem.findLowStock", InventoryItem.class)
                .getResultList();

        for (InventoryItem item : lowStock) {
            boolean alreadyAlerted = !em.createNamedQuery("Alert.findUnresolvedFor", Alert.class)
                    .setParameter("entityType", "InventoryItem")
                    .setParameter("entityId", item.getId())
                    .getResultList().isEmpty();

            if (!alreadyAlerted) {
                Alert alert = new Alert();
                alert.setAlertType("LOW_INVENTORY");
                alert.setEntityType("InventoryItem");
                alert.setEntityId(item.getId());
                alert.setMessage(item.getSku() + " below reorder level (" + item.getQuantityOnHand() + "/" + item.getReorderLevel() + ")");
                em.persist(alert);
            }
        }
    }
}