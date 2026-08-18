package lk.global.supplychain.exception;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class CustomsComplianceException extends Exception {
    public CustomsComplianceException(String message) {
        super(message);
    }
}