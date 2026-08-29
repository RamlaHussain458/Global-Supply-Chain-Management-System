package lk.global.supplychain.ejb;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lk.global.supplychain.entity.Alert;
import lk.global.supplychain.entity.InventoryItem;
import lk.global.supplychain.exception.InsufficientInventoryException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for InventoryServiceBean. Covers the two behaviours the
 * in-code comments call out explicitly: alerts must actually resolve on
 * restock, and the dedup guard in InventoryLowStockTimerBean depends on
 * that resolution happening correctly.
 */
@ExtendWith(MockitoExtension.class)
class InventoryServiceBeanTest {

    @Mock EntityManager em;

    private InventoryServiceBean newService() {
        InventoryServiceBean s = new InventoryServiceBean();
        setField(s, "em", em);
        return s;
    }

    private InventoryItem item(int qty, int reorder) {
        InventoryItem i = new InventoryItem();
        i.setId(1L);
        i.setSku("SKU-1");
        i.setQuantityOnHand(qty);
        i.setReorderLevel(reorder);
        return i;
    }

    @SuppressWarnings("unchecked")
    private TypedQuery<InventoryItem> stubFindBySku(InventoryItem result) {
        TypedQuery<InventoryItem> q = mock(TypedQuery.class);
        when(em.createNamedQuery("InventoryItem.findBySku", InventoryItem.class)).thenReturn(q);
        when(q.setParameter(anyString(), any())).thenReturn(q);
        when(q.getSingleResult()).thenReturn(result);
        return q;
    }

    @SuppressWarnings("unchecked")
    private TypedQuery<Alert> stubUnresolvedAlerts(List<Alert> result) {
        TypedQuery<Alert> q = mock(TypedQuery.class);
        when(em.createNamedQuery("Alert.findUnresolvedFor", Alert.class)).thenReturn(q);
        when(q.setParameter(anyString(), any())).thenReturn(q);
        when(q.getResultList()).thenReturn(result);
        return q;
    }

    @Test
    void adjustStock_throwsWhenGoingNegative() {
        stubFindBySku(item(5, 10));
        InventoryServiceBean service = newService();
        assertThrows(InsufficientInventoryException.class,
                () -> service.adjustStock("SKU-1", -10));
    }

    @Test
    void adjustStock_appliesDeltaWhenSufficient() throws Exception {
        InventoryItem stock = item(20, 10);
        stubFindBySku(stock);
        stubUnresolvedAlerts(List.of());

        newService().adjustStock("SKU-1", -5);
        assertEquals(15, stock.getQuantityOnHand());
    }

    @Test
    void adjustStock_resolvesOpenAlertsOnRestockAboveReorderLevel() throws Exception {
        InventoryItem stock = item(2, 10); // below reorder level
        stubFindBySku(stock);

        Alert openAlert = new Alert();
        openAlert.setResolved(false);
        stubUnresolvedAlerts(List.of(openAlert));

        newService().adjustStock("SKU-1", 15); // 2 -> 17, crosses reorder level of 10

        assertTrue(openAlert.isResolved(), "restocking above reorder level must resolve the open alert");
    }

    @Test
    void adjustStock_leavesAlertsUntouchedWhenStillBelowReorderLevel() throws Exception {
        InventoryItem stock = item(2, 10);
        stubFindBySku(stock);

        newService().adjustStock("SKU-1", 1); // 2 -> 3, still below 10

        verify(em, never()).createNamedQuery("Alert.findUnresolvedFor", Alert.class);
    }

    @Test
    void adjustStock_boundaryAtExactlyZero_isAllowed() throws Exception {
        InventoryItem stock = item(5, 10);
        stubFindBySku(stock);
        // NOTE: no stubUnresolvedAlerts() here on purpose. Landing on
        // exactly 0 with a reorderLevel of 10 means newQty(0) >=
        // reorderLevel(10) is false, so adjustStock() never even queries
        // Alert.findUnresolvedFor for this case — stubbing it anyway was
        // an UnnecessaryStubbingException under Mockito's strict stubs
        // (the default with MockitoExtension), since the mocked query
        // would never be called. Verify that directly below instead of
        // just not-caring.

        assertDoesNotThrow(() -> newService().adjustStock("SKU-1", -5));
        assertEquals(0, stock.getQuantityOnHand());
        verify(em, never()).createNamedQuery("Alert.findUnresolvedFor", Alert.class);
    }

    @Test
    void addItem_persistsAndReturnsTheSameItem() {
        InventoryItem item = item(10, 5);
        InventoryServiceBean service = newService();

        InventoryItem result = service.addItem(item);

        verify(em).persist(item);
        assertSame(item, result);
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    @Test
    void updatePrice_changesUnitPriceOnExistingItem() {
        InventoryItem stock = item(10, 5);
        stock.setUnitPrice(20.0);
        stubFindBySku(stock);

        newService().updatePrice("SKU-1", 25.0);

        assertEquals(25.0, stock.getUnitPrice());
    }
}
