package lk.global.supplychain.integration;

import jakarta.ejb.EJB;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.ejb.VendorService;
import lk.global.supplychain.entity.AuditLog;
import lk.global.supplychain.entity.Vendor;
import org.jboss.arquillian.container.test.api.Deployment;
import org.jboss.arquillian.junit5.ArquillianExtension;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * This is the one thing a Mockito interceptor test can never prove: that
 * the CDI interceptor binding (@Audited on VendorServiceBean) is actually
 * wired correctly in a real deployment. A typo in the binding annotation,
 * or a missing beans.xml entry, would still pass every unit test in
 * InterceptorUnitTest and silently do nothing here.
 *
 * Requires a running Payara/GlassFish server matching
 * src/test/resources/arquillian.xml. Run via Maven, not an IDE
 * single-test button: mvn verify -Parquillian-remote
 */
@Tag("integration")
@ExtendWith(ArquillianExtension.class)
class InterceptorChainIT {

    @Deployment
    public static JavaArchive createDeployment() {
        return TestDeployments.supplyChainEjbArchive();
    }

    @EJB private VendorService vendorService;
    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @Test
    void registerVendor_triggersAuditLoggingInterceptor() throws Exception {
        String uniqueName = "IT-Interceptor-Vendor-" + System.currentTimeMillis();
        Vendor v = new Vendor();
        v.setName(uniqueName);

        vendorService.registerVendor(v);

        List<AuditLog> logs = em.createQuery(
                        "SELECT a FROM AuditLog a WHERE a.entityType = :entityType ORDER BY a.occurredAt DESC",
                        AuditLog.class)
                .setParameter("entityType", "VendorServiceBean")
                .setMaxResults(5)
                .getResultList();

        assertFalse(logs.isEmpty(),
                "AuditLoggingInterceptor did not persist an entry — check @Audited binding on VendorServiceBean and beans.xml");
        assertTrue(logs.stream().anyMatch(l -> "METHOD_INVOKED".equals(l.getAction())));
    }
}
