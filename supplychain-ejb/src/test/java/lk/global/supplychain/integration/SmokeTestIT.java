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
