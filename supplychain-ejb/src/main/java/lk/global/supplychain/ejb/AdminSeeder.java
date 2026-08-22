package lk.global.supplychain.ejb;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.util.PasswordUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Seeds one default COORDINATOR account on application startup so the app is
 * usable immediately after deployment, without needing to call /auth/register
 * blind. Runs once; safe to redeploy repeatedly (checks before inserting).
 *
 * Default login:
 *   email:    admin@globaltrade.lk
 *   password: Admin@123
 *
 * Change or remove this class before submitting/production use — a
 * hardcoded default credential is fine for local dev, not for a real deploy.
 */
@Singleton
@Startup
public class AdminSeeder {

    private static final Logger LOG = Logger.getLogger(AdminSeeder.class.getName());

    private static final String DEFAULT_EMAIL = "admin@globaltrade.lk";
    private static final String DEFAULT_PASSWORD = "Admin@123";

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @Inject
    private PasswordUtil passwordUtil;

    @PostConstruct
    public void seed() {
        Long existing = em.createQuery(
                        "SELECT COUNT(u) FROM User u WHERE u.email = :email", Long.class)
                .setParameter("email", DEFAULT_EMAIL)
                .getSingleResult();

        if (existing != null && existing > 0) {
            LOG.info("AdminSeeder: default admin already present, skipping.");
            return;
        }

        User admin = new User();
        admin.setEmail(DEFAULT_EMAIL);
        admin.setName("System Coordinator");
        admin.setPassword(passwordUtil.hash(DEFAULT_PASSWORD));

        Set<String> roles = new HashSet<>();
        roles.add("COORDINATOR");
        admin.setRoles(roles);

        em.persist(admin);
        LOG.info("AdminSeeder: seeded default admin " + DEFAULT_EMAIL);
    }
}