package lk.global.supplychain.ejb;

import jakarta.ejb.Local;
import lk.global.supplychain.entity.Vendor;
import lk.global.supplychain.exception.DuplicateVendorException;

import java.util.List;

@Local
public interface VendorService {
    Vendor registerVendor(Vendor vendor) throws DuplicateVendorException;
    Vendor getVendor(Long id);
    List<Vendor> listVendors();
    void updatePerformanceRating(Long vendorId, double rating);
}
