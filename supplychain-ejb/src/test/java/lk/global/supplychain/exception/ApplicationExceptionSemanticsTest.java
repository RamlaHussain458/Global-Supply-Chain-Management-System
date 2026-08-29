package lk.global.supplychain.exception;

import jakarta.ejb.ApplicationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * These four exceptions differ in whether they force a container-managed
 * transaction rollback. That distinction can't be proven by a plain unit
 * test (rollback is enforced by the EJB container, not the exception
 * class) — see OrderTransactionIT for the real proof — but this guards
 * against someone accidentally flipping the annotation's rollback flag,
 * which would silently change transactional behaviour with no compiler
 * warning.
 */
class ApplicationExceptionSemanticsTest {

    @Test
    void insufficientInventory_forcesRollback() {
        assertTrue(annotationOf(InsufficientInventoryException.class).rollback(),
                "a failed stock adjustment must not leave a half-applied order");
    }

    @Test
    void shipmentNotFound_forcesRollback() {
        assertTrue(annotationOf(ShipmentNotFoundException.class).rollback());
    }

    @Test
    void customsCompliance_forcesRollback() {
        assertTrue(annotationOf(CustomsComplianceException.class).rollback(),
                "a shipment must not be marked CUSTOMS_CLEARED if its documents are invalid");
    }

    @Test
    void duplicateVendor_doesNotForceRollback() {
        assertFalse(annotationOf(DuplicateVendorException.class).rollback(),
                "a duplicate-name rejection is a validation failure, not a reason to discard an otherwise valid transaction");
    }

    @Test
    void allCustomExceptionsAreDeclaredApplicationExceptions() {
        // guards against a new exception type being added without the
        // annotation, which would make it a system exception instead —
        // triggering an EJBException wrapper and full transaction
        // rollback regardless of intent.
        for (Class<?> exceptionClass : new Class<?>[]{
                InsufficientInventoryException.class,
                ShipmentNotFoundException.class,
                CustomsComplianceException.class,
                DuplicateVendorException.class}) {
            assertNotNull(exceptionClass.getAnnotation(ApplicationException.class),
                    exceptionClass.getSimpleName() + " must be annotated @ApplicationException");
        }
    }

    private static ApplicationException annotationOf(Class<?> exceptionClass) {
        return exceptionClass.getAnnotation(ApplicationException.class);
    }
}
