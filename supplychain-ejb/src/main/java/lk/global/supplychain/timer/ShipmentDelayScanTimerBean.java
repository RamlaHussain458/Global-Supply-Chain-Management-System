package lk.global.supplychain.timer;

import jakarta.ejb.Schedule;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.Alert;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.ShipmentStatus;
import lk.global.supplychain.interceptor.Audited;

import java.time.Instant;
import java.util.List;


@Stateless
public class ShipmentDelayScanTimerBean {

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @Audited
    @Schedule(hour = "*", minute = "*/30", info = "ShipmentDelayScan",persistent = true)
    public void scanForDelays(){
        List<Shipment> delayed = em.createNamedQuery("Shipment.findDelayed", Shipment.class)
                .setParameter("now", Instant.now())
                .getResultList();

        for (Shipment s : delayed) {
            s.setStatus(ShipmentStatus.DELAYED);

            boolean alreadyAlerted = !em.createNamedQuery("Alert.findUnresolvedFor", Alert.class)
                    .setParameter("entityType", "Shipment")
                    .setParameter("entityId", s.getId())
                    .getResultList().isEmpty();

            if (!alreadyAlerted){
                Alert alert = new Alert();
                alert.setAlertType("SHIPMENT_DELAYED");
                alert.setEntityType("Shipment");
                alert.setEntityId(s.getId());
                alert.setMessage("Shipment " + s.getShipmentRef() + " has passed its customs deadline");
                em.persist(alert);
            }
        }
    }
}
