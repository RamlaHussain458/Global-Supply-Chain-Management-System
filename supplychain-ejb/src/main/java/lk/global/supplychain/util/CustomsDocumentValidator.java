package lk.global.supplychain.util;

import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.exception.CustomsComplianceException;

public class CustomsDocumentValidator {

    public static void validate(Shipment shipment) throws CustomsComplianceException {
        if (shipment.getOrigin() == null || shipment.getDestination() == null) {
            throw new CustomsComplianceException(
                    "Shipment " + shipment.getShipmentRef() + " missing origin/destination for customs clearance");
        }
        if (shipment.getCustomsDeadline() == null) {
            throw new CustomsComplianceException(
                    "Shipment " + shipment.getShipmentRef() + " missing customs deadline");
        }
        if (shipment.getHsCode() == null || shipment.getHsCode().isBlank()) {
            throw new CustomsComplianceException(
                    "Shipment " + shipment.getShipmentRef() + " missing HS code for customs classification");
        }
        if (shipment.getDeclaredValue() <= 0) {
            throw new CustomsComplianceException(
                    "Shipment " + shipment.getShipmentRef() + " has invalid or missing declared value");
        }
    }
}