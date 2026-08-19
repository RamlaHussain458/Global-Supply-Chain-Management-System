package lk.global.supplychain.ejb;

import jakarta.ejb.Local;
import lk.global.supplychain.entity.User;

@Local
public interface AuditLogLocal {
    void log(String entityType, Long entityId, String action, User performedBy, String details);
}
