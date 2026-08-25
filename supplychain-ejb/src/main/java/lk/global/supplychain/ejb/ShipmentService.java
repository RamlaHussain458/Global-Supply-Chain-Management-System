package lk.global.supplychain.ejb;

import jakarta.ejb.Local;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.ShipmentStatus;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.exception.CustomsComplianceException;
import lk.global.supplychain.exception.ShipmentNotFoundException;

import java.util.List;

@Local
public interface ShipmentService {
    Shipment createShipment(Shipment shipment);
    Shipment getShipment(long id) throws ShipmentNotFoundException;
    void updateStatus(Long shipmentId, ShipmentStatus newStatus, User actor) throws ShipmentNotFoundException, CustomsComplianceException;
    List<Shipment> findDelayedShipments();
    boolean canModify(Shipment shipment, User user);
    List<Shipment> listAll();

    /**
     * PENDING shipments (open to book onto) plus any shipment already tied
     * to one of this customer's own orders (so they can track it once
     * placed, regardless of its current status).
     */
    List<Shipment> listVisibleToCustomer(Long customerId);
}