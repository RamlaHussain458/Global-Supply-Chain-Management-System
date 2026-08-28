package lk.global.supplychain.timer;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lk.global.supplychain.entity.Alert;
import lk.global.supplychain.entity.InventoryItem;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.ShipmentStatus;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

/**
 * Covers ShipmentDelayScanTimerBean and InventoryLowStockTimerBean, the two
 * remaining @Schedule timers not covered by their own test class.
 */
@ExtendWith(MockitoExtension.class)
class ScanningTimerBeansTest {

    @Nested
    class ShipmentDelayScan {

        @Mock EntityManager em;

        @SuppressWarnings("unchecked")
        @Test
        void scanForDelays_marksDelayedAndRaisesAlertOnce() {
            ShipmentDelayScanTimerBean bean = new ShipmentDelayScanTimerBean();
            setField(bean, "em", em);

            Shipment s = new Shipment();
            s.setId(1L);
            s.setShipmentRef("SHP-1");
            s.setStatus(ShipmentStatus.IN_TRANSIT);

            TypedQuery<Shipment> shipQuery = mock(TypedQuery.class);
            when(em.createNamedQuery("Shipment.findDelayed", Shipment.class)).thenReturn(shipQuery);
            when(shipQuery.setParameter(anyString(), any())).thenReturn(shipQuery);
            when(shipQuery.getResultList()).thenReturn(List.of(s));

            TypedQuery<Alert> alertQuery = mock(TypedQuery.class);
            when(em.createNamedQuery("Alert.findUnresolvedFor", Alert.class)).thenReturn(alertQuery);
            when(alertQuery.setParameter(anyString(), any())).thenReturn(alertQuery);
            when(alertQuery.getResultList()).thenReturn(List.of());

            bean.scanForDelays();

            assertEquals(ShipmentStatus.DELAYED, s.getStatus());
            verify(em).persist(any(Alert.class));
        }

        @SuppressWarnings("unchecked")
        @Test
        void scanForDelays_doesNotDuplicateAlertOnRepeatedScans() {
            ShipmentDelayScanTimerBean bean = new ShipmentDelayScanTimerBean();
            setField(bean, "em", em);

            Shipment s = new Shipment();
            s.setId(1L);
            s.setStatus(ShipmentStatus.DELAYED);

            TypedQuery<Shipment> shipQuery = mock(TypedQuery.class);
            when(em.createNamedQuery("Shipment.findDelayed", Shipment.class)).thenReturn(shipQuery);
            when(shipQuery.setParameter(anyString(), any())).thenReturn(shipQuery);
            when(shipQuery.getResultList()).thenReturn(List.of(s));

            TypedQuery<Alert> alertQuery = mock(TypedQuery.class);
            when(em.createNamedQuery("Alert.findUnresolvedFor", Alert.class)).thenReturn(alertQuery);
            when(alertQuery.setParameter(anyString(), any())).thenReturn(alertQuery);
            when(alertQuery.getResultList()).thenReturn(List.of(new Alert())); // already alerted

            bean.scanForDelays();

            verify(em, never()).persist(any(Alert.class));
        }
    }

    @Nested
    class InventoryLowStockScan {

        @Mock EntityManager em;

        @SuppressWarnings("unchecked")
        @Test
        void scanLowStock_raisesAlertForEachUnalertedLowStockItem() {
            InventoryLowStockTimerBean bean = new InventoryLowStockTimerBean();
            setField(bean, "em", em);

            InventoryItem item = new InventoryItem();
            item.setId(1L);
            item.setSku("SKU-1");
            item.setQuantityOnHand(2);
            item.setReorderLevel(10);

            TypedQuery<InventoryItem> itemQuery = mock(TypedQuery.class);
            when(em.createNamedQuery("InventoryItem.findLowStock", InventoryItem.class)).thenReturn(itemQuery);
            when(itemQuery.getResultList()).thenReturn(List.of(item));

            TypedQuery<Alert> alertQuery = mock(TypedQuery.class);
            when(em.createNamedQuery("Alert.findUnresolvedFor", Alert.class)).thenReturn(alertQuery);
            when(alertQuery.setParameter(anyString(), any())).thenReturn(alertQuery);
            when(alertQuery.getResultList()).thenReturn(List.of());

            bean.scanLowStock();

            verify(em).persist(any(Alert.class));
        }

        @SuppressWarnings("unchecked")
        @Test
        void scanLowStock_skipsItemsAlreadyAlerted() {
            InventoryLowStockTimerBean bean = new InventoryLowStockTimerBean();
            setField(bean, "em", em);

            InventoryItem item = new InventoryItem();
            item.setId(1L);

            TypedQuery<InventoryItem> itemQuery = mock(TypedQuery.class);
            when(em.createNamedQuery("InventoryItem.findLowStock", InventoryItem.class)).thenReturn(itemQuery);
            when(itemQuery.getResultList()).thenReturn(List.of(item));

            TypedQuery<Alert> alertQuery = mock(TypedQuery.class);
            when(em.createNamedQuery("Alert.findUnresolvedFor", Alert.class)).thenReturn(alertQuery);
            when(alertQuery.setParameter(anyString(), any())).thenReturn(alertQuery);
            when(alertQuery.getResultList()).thenReturn(List.of(new Alert())); // already alerted

            bean.scanLowStock();

            verify(em, never()).persist(any(Alert.class));
        }
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
