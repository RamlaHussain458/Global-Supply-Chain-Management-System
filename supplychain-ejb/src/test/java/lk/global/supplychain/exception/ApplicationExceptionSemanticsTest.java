package lk.global.supplychain.exception;

import jakarta.ejb.ApplicationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;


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
