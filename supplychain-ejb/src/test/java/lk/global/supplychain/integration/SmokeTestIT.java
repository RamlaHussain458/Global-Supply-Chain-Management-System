package lk.global.supplychain.integration;

import jakarta.ejb.EJB;
import lk.global.supplychain.ejb.VendorService;
import org.jboss.arquillian.container.test.api.Deployment;
import org.jboss.arquillian.junit5.ArquillianExtension;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Run this FIRST, before the fuller integration tests below. If this
 * fails to deploy or the @EJB injection comes back null, the problem is
 * in your Arquillian/container wiring (arquillian.xml, adapter version,
 * persistence.xml on the test classpath) — fix that before debugging
 * anything else in this package.
 *
 * Requires a running Payara/GlassFish instance reachable per your
 * src/test/resources/arquillian.xml. Start the server first, then run
 * via Maven (NOT the IDE's individual-test run button — see the module's
 * testing notes for why that matters):
 *   mvn verify -Parquillian-remote -Dit.test=SmokeTestIT
 */
@Tag("integration")
@ExtendWith(ArquillianExtension.class)
class SmokeTestIT {

    @Deployment
    public static JavaArchive createDeployment() {
        return TestDeployments.supplyChainEjbArchive();
    }

    @EJB
    private VendorService vendorService;

    @Test
    void ejbIsInjectedByTheRealContainer() {
        assertNotNull(vendorService,
                "if this is null: check beans.xml is present and persistence.xml is on the deployment's classpath");
    }
}
