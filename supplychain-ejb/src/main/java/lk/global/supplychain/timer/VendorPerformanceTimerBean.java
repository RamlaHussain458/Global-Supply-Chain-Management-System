package lk.global.supplychain.timer;


import jakarta.ejb.Schedule;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.ShipmentStatus;
import lk.global.supplychain.entity.Vendor;
import lk.global.supplychain.interceptor.Audited;

import java.util.List;

@Stateless
public class VendorPerformanceTimerBean {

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

        }
    }
}
