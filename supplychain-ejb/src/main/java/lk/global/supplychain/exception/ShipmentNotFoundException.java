package lk.global.supplychain.exception;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class ShipmentNotFoundException extends Exception {
    public ShipmentNotFoundException(String message) {
        super(message);
    }
}