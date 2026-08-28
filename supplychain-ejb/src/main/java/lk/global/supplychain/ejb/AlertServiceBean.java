package lk.global.supplychain.ejb;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.Alert;

import java.util.List;

@Stateless
public class AlertServiceBean implements AlertService {

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Alert> findAllUnresolved() {
        return em.createNamedQuery("Alert.findAllUnresolved", Alert.class).getResultList();
    }

    // The delay/vendor-performance/customs-deadline alerts have no clean
    // automatic "condition fixed" signal the way low-stock does on restock
    // (see InventoryServiceBean), so a manual acknowledge/dismiss is the
    // only way those ones were ever going to stop piling up forever.
    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public boolean resolve(Long alertId) {
        Alert alert = em.find(Alert.class, alertId);
        if (alert == null) {
            return false;
        }
        alert.setResolved(true);
        return true;
    }
}