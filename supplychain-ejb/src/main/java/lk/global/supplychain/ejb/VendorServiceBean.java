package lk.global.supplychain.ejb;


import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.Vendor;
import lk.global.supplychain.exception.DuplicateVendorException;
import lk.global.supplychain.interceptor.Audited;

import java.util.List;

@Stateless
@Audited
public class VendorServiceBean implements VendorService{

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Vendor registerVendor(Vendor vendor) throws DuplicateVendorException {

        if (vendor.getName() == null || vendor.getName().isBlank()) {
            throw new IllegalArgumentException("Vendor name is required");
        }
        if (vendor.getContactEmail() == null || vendor.getContactEmail().isBlank()) {
            throw new IllegalArgumentException("Vendor contact email is required");
        }

        boolean exists = !em.createNamedQuery("Vendor.findByName", Vendor.class)
                .setParameter("name", vendor.getName())
                .getResultList().isEmpty();

        if (exists) {
            throw new DuplicateVendorException("Vendor already registered: "+ vendor.getName());
        }

        em.persist(vendor);
        return vendor;
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public Vendor getVendor(Long id) {
        return em.find(Vendor.class, id);
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Vendor> listVendors() {
        return em.createNamedQuery("Vendor.findAll", Vendor.class).getResultList();
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void updatePerformanceRating(Long vendorId, double rating) {
        Vendor vendor = em.find(Vendor.class, vendorId);
        if (vendor != null) {
            vendor.setPerformanceRating(rating);
        }
    }
}
