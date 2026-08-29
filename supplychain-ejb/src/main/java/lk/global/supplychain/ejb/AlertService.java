package lk.global.supplychain.ejb;

import jakarta.ejb.Local;
import lk.global.supplychain.entity.Alert;
import java.util.List;

@Local
public interface AlertService {
    List<Alert> findAllUnresolved();
    boolean resolve(Long alertId);
}