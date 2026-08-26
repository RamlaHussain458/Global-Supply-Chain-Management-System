package lk.global.supplychain.ejb;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.Order;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.ShipmentStatus;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.exception.CustomsComplianceException;
import lk.global.supplychain.exception.ShipmentNotFoundException;
import lk.global.supplychain.interceptor.Audited;
import lk.global.supplychain.timer.CustomsDeadlineTimerBean;
import lk.global.supplychain.util.CustomsDocumentValidator;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;

@Stateless
public class ShipmentServiceBean implements ShipmentService{

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @EJB
    private AuditLogLocal auditLog;

    @EJB
    private CarrierGatewayService carrierGateway;

    @EJB
    private CustomsDeadlineTimerBean customsDeadlineTimerBean;

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Shipment createShipment(Shipment shipment) {
        // the incoming shipment.vendor (if any) is a detached JSON-deserialized
        // stub with only an id set — re-fetch the managed entity rather than
        // persisting a reference to something not in this persistence context.
        if (shipment.getVendor() != null && shipment.getVendor().getId() != null) {
            shipment.setVendor(em.find(lk.global.supplychain.entity.Vendor.class, shipment.getVendor().getId()));
        } else {
            shipment.setVendor(null);
        }
        shipment.setStatus(ShipmentStatus.PENDING);
        em.persist(shipment);
        customsDeadlineTimerBean.scheduleReminder(shipment.getId(), shipment.getCustomsDeadline());
        auditLog.log("Shipment", shipment.getId(), "CREATED", shipment.getCoordinator(),
                "Shipment " + shipment.getShipmentRef() + " created");
        return shipment;
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public Shipment getShipment(long id) throws ShipmentNotFoundException {
        Shipment shipment =  em.find(Shipment.class, id);
        if (shipment == null) {
            throw new ShipmentNotFoundException("No shipment found with id " + id);
        }
        return shipment;
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    @Audited
    public void updateStatus(Long shipmentId, ShipmentStatus newStatus, User actor) throws ShipmentNotFoundException, CustomsComplianceException {

        Shipment shipment = em.find(Shipment.class, shipmentId);
        if (shipment == null) {
            throw new ShipmentNotFoundException("No shipment found with id " + shipmentId);
        }

        if (newStatus == ShipmentStatus.CUSTOMS_CLEARED){
            CustomsDocumentValidator.validate(shipment);
        }

        ShipmentStatus oldStatus = shipment.getStatus();
        shipment.setStatus(newStatus);

        if (newStatus == ShipmentStatus.CUSTOMS_CLEARED || newStatus == ShipmentStatus.DELIVERED) {
            customsDeadlineTimerBean.cancelReminder(shipmentId);
        }

        carrierGateway.trackShipment(shipment.getShipmentRef());

        auditLog.log("Shipment", shipment.getId(), "STATUS_CHANGED",actor, oldStatus +" --> "+newStatus);

    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Shipment> findDelayedShipments() {

        return em.createNamedQuery("Shipment.findDelayed", Shipment.class)
                .setParameter("now", Instant.now())
                .getResultList();
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public boolean canModify(Shipment shipment, User user) {

        // was user.getRoles().contains("ADMIN") — no such role exists in
        // this app (the equivalent role is "COORDINATOR"), so this override
        // never actually fired; only the exact assigned coordinator could
        // ever update a shipment's status, even other coordinators couldn't.
        boolean isCoordinator = user.getRoles().contains("COORDINATOR");
        boolean isAssignedCoordinator = shipment.getCoordinator() != null
                && shipment.getCoordinator().getId().equals(user.getId());

        return isCoordinator || isAssignedCoordinator;
    }


    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Shipment> listAll() {
        return em.createNamedQuery("Shipment.findAll", Shipment.class).getResultList();
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Shipment> listVisibleToCustomer(Long customerId) {
        List<Shipment> pending = em.createQuery(
                        "SELECT s FROM Shipment s WHERE s.status = :status ORDER BY s.createdAt DESC", Shipment.class)
                .setParameter("status", ShipmentStatus.PENDING)
                .getResultList();

        List<Shipment> own = em.createQuery(
                        "SELECT DISTINCT o.shipment FROM Order o WHERE o.customer.id = :customerId", Shipment.class)
                .setParameter("customerId", customerId)
                .getResultList();

        // same EntityManager/persistence context for both queries, so equal
        // rows come back as the same managed instance — a LinkedHashSet
        // dedupes correctly and keeps "own" shipments first.
        LinkedHashSet<Shipment> merged = new LinkedHashSet<>(own);
        merged.addAll(pending);
        return List.copyOf(merged);
    }
}