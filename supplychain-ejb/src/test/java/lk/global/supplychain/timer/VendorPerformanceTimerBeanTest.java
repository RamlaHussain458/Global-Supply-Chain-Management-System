package lk.global.supplychain.timer;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lk.global.supplychain.entity.Alert;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.ShipmentStatus;
import lk.global.supplychain.entity.Vendor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VendorPerformanceTimerBeanTest {

    @Mock EntityManager em;

    private VendorPerformanceTimerBean newBean() {
        VendorPerformanceTimerBean bean = new VendorPerformanceTimerBean();
        setField(bean, "em", em);
        return bean;
    }

    private Shipment shipmentWithStatus(ShipmentStatus status) {
        Shipment s = new Shipment();
        s.setStatus(status);
        return s;
    }

    @SuppressWarnings("unchecked")
    @Test
    void recalculateRatings_raisesAlertWhenRatingDropsBelowThreshold() {
        Vendor v = new Vendor();
        v.setId(1L);
        v.setName("SlowFreight");

        TypedQuery<Vendor> vendorQuery = mock(TypedQuery.class);
        when(em.createNamedQuery("Vendor.findAll", Vendor.class)).thenReturn(vendorQuery);
        when(vendorQuery.getResultList()).thenReturn(List.of(v));

        // 1 on-time out of 5 shipments -> rating 1.0, below the 3.0 threshold
        List<Shipment> shipments = List.of(
                shipmentWithStatus(ShipmentStatus.DELIVERED),
                shipmentWithStatus(ShipmentStatus.DELAYED),
                shipmentWithStatus(ShipmentStatus.DELAYED),
                shipmentWithStatus(ShipmentStatus.DELAYED),
                shipmentWithStatus(ShipmentStatus.DELAYED));

        TypedQuery<Shipment> shipQuery = mock(TypedQuery.class);
        when(em.createNamedQuery("Shipment.findByVendor", Shipment.class)).thenReturn(shipQuery);
        when(shipQuery.setParameter(anyString(), any())).thenReturn(shipQuery);
        when(shipQuery.getResultList()).thenReturn(shipments);

        TypedQuery<Alert> alertQuery = mock(TypedQuery.class);
        when(em.createNamedQuery("Alert.findUnresolvedFor", Alert.class)).thenReturn(alertQuery);
        when(alertQuery.setParameter(anyString(), any())).thenReturn(alertQuery);
        when(alertQuery.getResultList()).thenReturn(List.of());

        newBean().recalculateRatings();

        assertEquals(1.0, v.getPerformanceRating());
        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(em).persist(captor.capture());
        assertEquals("LOW_VENDOR_PERFORMANCE", captor.getValue().getAlertType());
    }

    @SuppressWarnings("unchecked")
    @Test
    void recalculateRatings_doesNotAlertWhenRatingIsHealthy() {
        Vendor v = new Vendor();
        v.setId(2L);
        v.setName("ReliableCo");

        TypedQuery<Vendor> vendorQuery = mock(TypedQuery.class);
        when(em.createNamedQuery("Vendor.findAll", Vendor.class)).thenReturn(vendorQuery);
        when(vendorQuery.getResultList()).thenReturn(List.of(v));

        List<Shipment> shipments = List.of(
                shipmentWithStatus(ShipmentStatus.DELIVERED),
                shipmentWithStatus(ShipmentStatus.DELIVERED),
                shipmentWithStatus(ShipmentStatus.DELIVERED),
                shipmentWithStatus(ShipmentStatus.DELIVERED),
                shipmentWithStatus(ShipmentStatus.DELAYED));

        TypedQuery<Shipment> shipQuery = mock(TypedQuery.class);
        when(em.createNamedQuery("Shipment.findByVendor", Shipment.class)).thenReturn(shipQuery);
        when(shipQuery.setParameter(anyString(), any())).thenReturn(shipQuery);
        when(shipQuery.getResultList()).thenReturn(shipments);

        newBean().recalculateRatings();

        assertEquals(4.0, v.getPerformanceRating());
        verify(em, never()).persist(any(Alert.class));
    }

    @SuppressWarnings("unchecked")
    @Test
    void recalculateRatings_skipsVendorsWithNoShipments() {
        Vendor v = new Vendor();
        v.setId(3L);

        TypedQuery<Vendor> vendorQuery = mock(TypedQuery.class);
        when(em.createNamedQuery("Vendor.findAll", Vendor.class)).thenReturn(vendorQuery);
        when(vendorQuery.getResultList()).thenReturn(List.of(v));

        TypedQuery<Shipment> shipQuery = mock(TypedQuery.class);
        when(em.createNamedQuery("Shipment.findByVendor", Shipment.class)).thenReturn(shipQuery);
        when(shipQuery.setParameter(anyString(), any())).thenReturn(shipQuery);
        when(shipQuery.getResultList()).thenReturn(List.of());

        newBean().recalculateRatings();

        assertEquals(0.0, v.getPerformanceRating(), "untouched vendors keep the default rating");
        verify(em, never()).persist(any());
    }

    @SuppressWarnings("unchecked")
    @Test
    void recalculateRatings_doesNotDuplicateAlertWhenOneIsAlreadyOpen() {
        Vendor v = new Vendor();
        v.setId(4L);

        TypedQuery<Vendor> vendorQuery = mock(TypedQuery.class);
        when(em.createNamedQuery("Vendor.findAll", Vendor.class)).thenReturn(vendorQuery);
        when(vendorQuery.getResultList()).thenReturn(List.of(v));

        List<Shipment> shipments = List.of(shipmentWithStatus(ShipmentStatus.DELAYED));
        TypedQuery<Shipment> shipQuery = mock(TypedQuery.class);
        when(em.createNamedQuery("Shipment.findByVendor", Shipment.class)).thenReturn(shipQuery);
        when(shipQuery.setParameter(anyString(), any())).thenReturn(shipQuery);
        when(shipQuery.getResultList()).thenReturn(shipments);

        Alert alreadyOpen = new Alert();
        TypedQuery<Alert> alertQuery = mock(TypedQuery.class);
        when(em.createNamedQuery("Alert.findUnresolvedFor", Alert.class)).thenReturn(alertQuery);
        when(alertQuery.setParameter(anyString(), any())).thenReturn(alertQuery);
        when(alertQuery.getResultList()).thenReturn(List.of(alreadyOpen));

        newBean().recalculateRatings();

        verify(em, never()).persist(any(Alert.class));
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
