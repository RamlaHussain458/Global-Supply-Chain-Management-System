package lk.global.supplychain.timer;

import jakarta.ejb.Schedule;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.interceptor.Audited;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Stateless
public class AuditRetentionTimerBean {

    private static final int RETENTION_DAYS = 90;

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @Audited
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    @Schedule(dayOfWeek = "Sun", hour = "3", minute = "0", info = "AuditRetentionPurge", persistent = true)
    public void purgeOldEntries() {
        Instant cutoff = Instant.now().minus(RETENTION_DAYS, ChronoUnit.DAYS);
        int deleted = em.createNamedQuery("AuditLog.purgeOlderThan")
                .setParameter("cutoff", cutoff)
                .executeUpdate();
        System.out.println("[RETENTION] Purged " + deleted + " audit log entries older than " + RETENTION_DAYS + " days");
    }
}