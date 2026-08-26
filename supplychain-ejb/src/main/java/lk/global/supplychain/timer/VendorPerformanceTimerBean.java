package lk.global.supplychain.timer;


import jakarta.ejb.Schedule;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.Alert;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.ShipmentStatus;
import lk.global.supplychain.entity.Vendor;
import lk.global.supplychain.interceptor.Audited;

import java.util.List;

@Stateless
public class VendorPerformanceTimerBean {

    private static final double LOW_PERFORMANCE_THRESHOLD = 3.0;

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;


    @Audited
    @Schedule(hour = "2", minute = "0", info = "VendorPerformanceRecalc", persistent = true)
    public void recalculateRatings(){
        List<Vendor> vendors = em.createNamedQuery("Vendor.findAll", Vendor.class).getResultList();

        for (Vendor v : vendors){
            List<Shipment> shipments = em.createNamedQuery("Shipment.findByVendor", Shipment.class)
                    .setParameter("vendor", v)
                    .getResultList();
            if (shipments.isEmpty()) continue;

            long onTime = shipments.stream()
                    .filter(s -> s.getStatus() != ShipmentStatus.DELAYED)
                    .count();

            double rating = (onTime * 5.0) / shipments.size();
            v.setPerformanceRating(Math.round(rating * 10.0) / 10.0);

            // was previously silent — every other timer in this app raises an
            // Alert when it finds something worth a human's attention; this
            // one recalculated ratings but never surfaced a bad one.
            if (v.getPerformanceRating() < LOW_PERFORMANCE_THRESHOLD) {
                boolean alreadyAlerted = !em.createNamedQuery("Alert.findUnresolvedFor", Alert.class)
                        .setParameter("entityType", "Vendor")
                        .setParameter("entityId", v.getId())
                        .getResultList().isEmpty();

                if (!alreadyAlerted) {
                    Alert alert = new Alert();
                    alert.setAlertType("LOW_VENDOR_PERFORMANCE");
                    alert.setEntityType("Vendor");
                    alert.setEntityId(v.getId());
                    alert.setMessage(v.getName() + " rating dropped to " + v.getPerformanceRating() + "/5.0");
                    em.persist(alert);
                }
            }
        }
    }
}