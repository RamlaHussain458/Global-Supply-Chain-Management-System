package lk.global.supplychain.util;

import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.exception.CustomsComplianceException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class CustomsDocumentValidatorTest {

    private Shipment validShipment() {
        Shipment s = new Shipment();
        s.setShipmentRef("SHP-1");
        s.setOrigin("LK");
        s.setDestination("US");
        s.setCustomsDeadline(Instant.now().plusSeconds(86400));
        s.setHsCode("8471.30");
        s.setDeclaredValue(500.0);
        return s;
    }

    @Test
    void validate_passesForACompleteShipment() {
        assertDoesNotThrow(() -> CustomsDocumentValidator.validate(validShipment()));
    }

    @Test
    void validate_rejectsMissingOrigin() {
        Shipment s = validShipment();
        s.setOrigin(null);
        CustomsComplianceException ex = assertThrows(CustomsComplianceException.class,
                () -> CustomsDocumentValidator.validate(s));
        assertTrue(ex.getMessage().contains("origin/destination"));
    }

    @Test
    void validate_rejectsMissingDestination() {
        Shipment s = validShipment();
        s.setDestination(null);
        assertThrows(CustomsComplianceException.class, () -> CustomsDocumentValidator.validate(s));
    }

    @Test
    void validate_rejectsMissingCustomsDeadline() {
        Shipment s = validShipment();
        s.setCustomsDeadline(null);
        CustomsComplianceException ex = assertThrows(CustomsComplianceException.class,
                () -> CustomsDocumentValidator.validate(s));
        assertTrue(ex.getMessage().contains("customs deadline"));
    }

    @Test
    void validate_rejectsNullHsCode() {
        Shipment s = validShipment();
        s.setHsCode(null);
        assertThrows(CustomsComplianceException.class, () -> CustomsDocumentValidator.validate(s));
    }

    @Test
    void validate_rejectsBlankHsCode() {
        Shipment s = validShipment();
        s.setHsCode("   ");
        assertThrows(CustomsComplianceException.class, () -> CustomsDocumentValidator.validate(s));
    }

    @Test
    void validate_rejectsZeroDeclaredValue() {
        Shipment s = validShipment();
        s.setDeclaredValue(0);
        CustomsComplianceException ex = assertThrows(CustomsComplianceException.class,
                () -> CustomsDocumentValidator.validate(s));
        assertTrue(ex.getMessage().contains("declared value"));
    }

    @Test
    void validate_rejectsNegativeDeclaredValue() {
        Shipment s = validShipment();
        s.setDeclaredValue(-100.0);
        assertThrows(CustomsComplianceException.class, () -> CustomsDocumentValidator.validate(s));
    }

    @Test
    void validate_messageIdentifiesTheShipmentByRef() {
        Shipment s = validShipment();
        s.setShipmentRef("SHP-UNIQUE-99");
        s.setOrigin(null);
        CustomsComplianceException ex = assertThrows(CustomsComplianceException.class,
                () -> CustomsDocumentValidator.validate(s));
        assertTrue(ex.getMessage().contains("SHP-UNIQUE-99"));
    }
}
