package lk.global.supplychain.integration;

import jakarta.ejb.EJB;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.ejb.ShipmentService;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.ShipmentStatus;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.exception.CustomsComplianceException;
import org.jboss.arquillian.container.test.api.Deployment;
import org.jboss.arquillian.junit5.ArquillianExtension;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;


@Tag("integration")
@ExtendWith(ArquillianExtension.class)
class CustomsComplianceIT {

    @Deployment
    public static JavaArchive createDeployment() {
        return TestDeployments.supplyChainEjbArchive();
    }

    @EJB
    private ShipmentService shipmentService;

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @Test
    void updateStatus_rollsBackWhenCustomsDocsIncomplete() {

        Shipment shipment = new Shipment();
        shipment.setShipmentRef("IT-CUSTOMS-" + System.currentTimeMillis());
        shipment.setOrigin("Colombo");
        shipment.setDestination("Singapore");
        shipment.setCustomsDeadline(Instant.now().plusSeconds(3600));
        shipment.setDeclaredValue(1000.0);

        Shipment created = shipmentService.createShipment(shipment);
        Long id = created.getId();

        assertThrows(CustomsComplianceException.class, () ->
                shipmentService.updateStatus(id, ShipmentStatus.CUSTOMS_CLEARED, new User()));

        Shipment reloaded = em.find(Shipment.class, id);
        assertEquals(ShipmentStatus.PENDING, reloaded.getStatus(),
                "CustomsComplianceException(rollback=true) must leave the shipment's status unchanged");
    }
}