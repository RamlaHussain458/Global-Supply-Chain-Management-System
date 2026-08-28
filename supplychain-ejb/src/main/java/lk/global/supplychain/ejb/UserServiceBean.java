package lk.global.supplychain.ejb;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.entity.Vendor;
import lk.global.supplychain.exception.DuplicateVendorException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Stateless
public class UserServiceBean implements UserService {

    // Roles a coordinator may grant from the Team panel. COORDINATOR itself
    // is deliberately excluded from here too — promoting someone to
    // coordinator is left to the seeded account / direct DB action, so there
    // is always exactly one deliberate path to the highest privilege level,
    // not two.
    private static final Set<String> GRANTABLE_ROLES = Set.of(
            "CUSTOMS_AGENT", "WAREHOUSE_MANAGER", "VENDOR_REP", "CUSTOMER"
    );

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public User register(User user) throws DuplicateVendorException {
        if (findByEmail(user.getEmail()) != null) {
            throw new DuplicateVendorException("Email already registered: " + user.getEmail());
        }
        em.persist(user);
        return user;
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public User findByEmail(String email) {
        try {
            return em.createNamedQuery("User.findByEmail", User.class)
                    .setParameter("email", email)
                    .getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<User> listAll() {
        return em.createQuery("SELECT u FROM User u ORDER BY u.name", User.class).getResultList();
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public User assignRoles(Long userId, Set<String> roles, Long vendorId) {
        User user = em.find(User.class, userId);
        if (user == null) {
            return null;
        }
        Set<String> filtered = new HashSet<>();
        for (String role : roles) {
            if (GRANTABLE_ROLES.contains(role)) {
                filtered.add(role);
            }
        }
        if (filtered.isEmpty()) {
            filtered.add("CUSTOMER");
        }
        user.setRoles(filtered);

        // VENDOR_REP is the only role tied to a specific company — without
        // this, a vendor rep account had no way to be scoped to their own
        // employer's shipments at all.
        if (filtered.contains("VENDOR_REP") && vendorId != null) {
            user.setVendor(em.find(Vendor.class, vendorId));
        } else if (!filtered.contains("VENDOR_REP")) {
            user.setVendor(null);
        }
        return user;
    }
}