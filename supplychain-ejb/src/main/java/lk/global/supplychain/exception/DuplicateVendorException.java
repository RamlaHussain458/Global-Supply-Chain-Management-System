package lk.global.supplychain.exception;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = false)
public class DuplicateVendorException extends Exception {
    public DuplicateVendorException(String message) {
        super(message);
    }
}