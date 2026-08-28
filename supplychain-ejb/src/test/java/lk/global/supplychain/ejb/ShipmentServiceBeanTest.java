package lk.global.supplychain.ejb;

import jakarta.persistence.EntityManager;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.ShipmentStatus;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.exception.CustomsComplianceException;
import lk.global.supplychain.exception.ShipmentNotFoundException;
import lk.global.supplychain.timer.CustomsDeadlineTimerBean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ShipmentServiceBean, including regression coverage for the
 * two authorization bugs documented in canModify()'s comments: coordinators
 * other than the assigned one being wrongly rejected, and CUSTOMS_AGENT
 * never being granted access despite being allowed to call the REST
 * endpoint.
 */
@ExtendWith(MockitoExtension.class)
class ShipmentServiceBeanTest {

    @Mock EntityManager em;
    @Mock AuditLogLocal auditLog;
    @Mock CarrierGatewayService carrierGateway;
    @Mock CustomsDeadlineTimerBean customsDeadlineTimerBean;

    private ShipmentServiceBean newService() {
        ShipmentServiceBean s = new ShipmentServiceBean();
        setField(s, "em", em);
        setField(s, "auditLog", auditLog);
        setField(s, "carrierGateway", carrierGateway);
        setField(s, "customsDeadlineTimerBean", customsDeadlineTimerBean);
        return s;
    }

    private Shipment validShipmentForCustoms() {
        Shipment s = new Shipment();
        s.setId(1L);
        s.setShipmentRef("SHP-1");
        s.setOrigin("LK");
        s.setDestination("US");
        s.setCustomsDeadline(Instant.now().plusSeconds(86400));
        s.setHsCode("8471.30");
        s.setDeclaredValue(500.0);
        s.setStatus(ShipmentStatus.IN_TRANSIT);
        return s;
    }

    @Test
    void getShipment_throwsWhenNotFound() {
        when(em.find(Shipment.class, 42L)).thenReturn(null);
        assertThrows(ShipmentNotFoundException.class, () -> newService().getShipment(42));
    }

    @Test
    void updateStatus_rejectsCustomsClearedWithoutValidCustomsDocs() {
        Shipment shipment = validShipmentForCustoms();
        shipment.setHsCode(null); // incomplete customs documentation
        when(em.find(Shipment.class, 1L)).thenReturn(shipment);

        assertThrows(CustomsComplianceException.class,
                () -> newService().updateStatus(1L, ShipmentStatus.CUSTOMS_CLEARED, new User()));
        assertEquals(ShipmentStatus.IN_TRANSIT, shipment.getStatus(), "status must not change if validation fails");
    }

    @Test
    void updateStatus_acceptsCustomsClearedWithCompleteDocs() throws Exception {
        Shipment shipment = validShipmentForCustoms();
        when(em.find(Shipment.class, 1L)).thenReturn(shipment);

        newService().updateStatus(1L, ShipmentStatus.CUSTOMS_CLEARED, new User());

        assertEquals(ShipmentStatus.CUSTOMS_CLEARED, shipment.getStatus());
        verify(customsDeadlineTimerBean).cancelReminder(1L);
        verify(carrierGateway).trackShipment("SHP-1");
        verify(auditLog).log(eq("Shipment"), eq(1L), eq("STATUS_CHANGED"), any(), anyString());
    }

    @Test
    void updateStatus_requiresReasonForCustomsHold() {
        Shipment shipment = validShipmentForCustoms();
        when(em.find(Shipment.class, 1L)).thenReturn(shipment);

        assertThrows(CustomsComplianceException.class,
                () -> newService().updateStatus(1L, ShipmentStatus.CUSTOMS_HOLD, new User(), "  "));
    }

    @Test
    void updateStatus_acceptsCustomsHoldWithReason() throws Exception {
        Shipment shipment = validShipmentForCustoms();
        when(em.find(Shipment.class, 1L)).thenReturn(shipment);

        newService().updateStatus(1L, ShipmentStatus.CUSTOMS_HOLD, new User(), "Missing invoice");

        assertEquals(ShipmentStatus.CUSTOMS_HOLD, shipment.getStatus());
    }

    @Test
    void canModify_allowsTheAssignedCoordinator() {
        Shipment shipment = new Shipment();
        User assignedCoordinator = new User();
        assignedCoordinator.setId(1L);
        assignedCoordinator.setRoles(Set.of("COORDINATOR"));
        shipment.setCoordinator(assignedCoordinator);

        assertTrue(newService().canModify(shipment, assignedCoordinator));
    }

    @Test
    void canModify_allowsAnyCoordinatorNotJustTheAssignedOne() {
        // regression test for the bug the in-code comment documents:
        // canModify used to reject every coordinator except the exact
        // assigned one.
        Shipment shipment = new Shipment();
        User assignedCoordinator = new User();
        assignedCoordinator.setId(1L);
        shipment.setCoordinator(assignedCoordinator);

        User otherCoordinator = new User();
        otherCoordinator.setId(2L);
        otherCoordinator.setRoles(Set.of("COORDINATOR"));

        assertTrue(newService().canModify(shipment, otherCoordinator));
    }

    @Test
    void canModify_allowsCustomsAgent() {
        // regression test: CUSTOMS_AGENT could call the REST endpoint via
        // @RolesAllowed but used to be rejected by this programmatic check.
        Shipment shipment = new Shipment();
        User customsAgent = new User();
        customsAgent.setId(3L);
        customsAgent.setRoles(Set.of("CUSTOMS_AGENT"));

        assertTrue(newService().canModify(shipment, customsAgent));
    }

    @Test
    void canModify_rejectsUnrelatedUser() {
        Shipment shipment = new Shipment();
        User coordinator = new User();
        coordinator.setId(1L);
        shipment.setCoordinator(coordinator);

        User unrelatedUser = new User();
        unrelatedUser.setId(9L);
        unrelatedUser.setRoles(Set.of("VENDOR_REP"));

        assertFalse(newService().canModify(shipment, unrelatedUser));
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
