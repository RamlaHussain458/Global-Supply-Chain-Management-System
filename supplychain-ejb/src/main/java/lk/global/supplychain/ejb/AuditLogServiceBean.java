package lk.global.supplychain.ejb;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.AuditLog;
import lk.global.supplychain.entity.User;

import java.util.List;

@Stateless
public class AuditLogServiceBean implements AuditLogLocal {

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void log(String entityType, Long entityId, String action, User performedBy, String details) {
        AuditLog entry = new AuditLog();
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setAction(action);
        entry.setPerformedBy(performedBy);
        entry.setDetails(details);
        em.persist(entry);
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<AuditLog> findRecent(int limit) {
        return em.createQuery("SELECT a FROM AuditLog a ORDER BY a.occurredAt DESC", AuditLog.class)
                .setMaxResults(limit)
                .getResultList();
    }
}