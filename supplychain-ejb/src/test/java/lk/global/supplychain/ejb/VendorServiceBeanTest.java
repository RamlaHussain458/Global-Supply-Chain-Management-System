package lk.global.supplychain.ejb;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lk.global.supplychain.entity.Vendor;
import lk.global.supplychain.exception.DuplicateVendorException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VendorServiceBeanTest {

    @Mock EntityManager em;

    private VendorServiceBean newService() {
        VendorServiceBean s = new VendorServiceBean();
        setField(s, "em", em);
        return s;
    }

    @SuppressWarnings("unchecked")
    private TypedQuery<Vendor> stubFindByName(List<Vendor> result) {
        TypedQuery<Vendor> q = mock(TypedQuery.class);
        when(em.createNamedQuery("Vendor.findByName", Vendor.class)).thenReturn(q);
        when(q.setParameter(anyString(), any())).thenReturn(q);
        when(q.getResultList()).thenReturn(result);
        return q;
    }

    @Test
    void registerVendor_rejectsDuplicateName() {
        Vendor existing = new Vendor();
        existing.setName("Acme Freight");
        stubFindByName(List.of(existing));

        Vendor incoming = new Vendor();
        incoming.setName("Acme Freight");
        incoming.setContactEmail("ops@acmefreight.com");

        assertThrows(DuplicateVendorException.class, () -> newService().registerVendor(incoming));
        verify(em, never()).persist(any());
    }

    @Test
    void registerVendor_rejectsMissingName() {
        Vendor vendor = new Vendor();
        vendor.setContactEmail("ops@acmelogistics.com");

        assertThrows(IllegalArgumentException.class, () -> newService().registerVendor(vendor));
    }

    @Test
    void registerVendor_rejectsMissingContactEmail() {
        Vendor vendor = new Vendor();
        vendor.setName("Acme Logistics");

        assertThrows(IllegalArgumentException.class, () -> newService().registerVendor(vendor));
    }

    @Test
    void registerVendor_persistsWhenNameIsUnique() throws Exception {
        stubFindByName(List.of());
        Vendor incoming = new Vendor();
        incoming.setName("New Vendor Co");
        incoming.setContactEmail("contact@newvendorco.com");

        Vendor result = newService().registerVendor(incoming);

        verify(em).persist(incoming);
        assertSame(incoming, result);
    }

    @Test
    void updatePerformanceRating_updatesWhenVendorExists() {
        Vendor vendor = new Vendor();
        vendor.setId(1L);
        when(em.find(Vendor.class, 1L)).thenReturn(vendor);

        newService().updatePerformanceRating(1L, 4.2);

        assertEquals(4.2, vendor.getPerformanceRating());
    }

    @Test
    void updatePerformanceRating_doesNothingWhenVendorMissing() {
        when(em.find(Vendor.class, 99L)).thenReturn(null);
        assertDoesNotThrow(() -> newService().updatePerformanceRating(99L, 4.2));
    }

    @Test
    void getVendor_delegatesToEntityManagerFind() {
        Vendor vendor = new Vendor();
        vendor.setId(5L);
        when(em.find(Vendor.class, 5L)).thenReturn(vendor);

        assertSame(vendor, newService().getVendor(5L));
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
