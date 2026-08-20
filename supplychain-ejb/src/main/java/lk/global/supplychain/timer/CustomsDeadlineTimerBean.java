package lk.global.supplychain.timer;


import jakarta.annotation.Resource;
import jakarta.ejb.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.Alert;
import lk.global.supplychain.interceptor.Audited;

import java.io.Serializable;
import java.time.Instant;
import java.util.Date;


@Stateless
public class CustomsDeadlineTimerBean {

    @Resource
    private TimerService timerService;

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    public void scheduleReminder(Long shipmentId, Instant customsDeadline){
        TimerConfig config = new TimerConfig();
        config.setInfo(new TimerInfo("CUSTOMS_REMINDER",shipmentId));
        config.setPersistent(true);

        Date fireAt = Date.from(customsDeadline.minusSeconds(86400));
        timerService.createSingleActionTimer(fireAt,config);
    }

    @Audited
    @Timeout
    public void onReminder(Timer timer){
        Serializable info =timer.getInfo();
        if(info instanceof TimerInfo ti){
            Alert alert = new Alert();
            alert.setAlertType("CUSTOMS_DEADLINE_APPROACHING");
            alert.setEntityType("Shipment");
            alert.setEntityId(ti.getEntityId());
            alert.setMessage("Shipment "+ti.getEntityId());
            em.persist(alert);
        }
    }

    public void cancelReminder(Long shipmentId) {
        timerService.getAllTimers().forEach(t -> {
            Serializable info = t.getInfo();
            if (info instanceof TimerInfo ti
                    && "CUSTOMS_REMINDER".equals(ti.getTaskType())
                    && ti.getEntityId().equals(shipmentId)) {
                t.cancel();
            }
        });
    }
}
