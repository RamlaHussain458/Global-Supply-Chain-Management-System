package lk.global.supplychain.integration;

import org.jboss.shrinkwrap.api.Filters;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.jboss.shrinkwrap.resolver.api.maven.Maven;

import java.io.File;

/**
 * Shared deployment builder for every Arquillian {@code *IT} test in this
 * package.
 * <p>
 * The bare {@code JavaArchive} these tests deploy only contains {@code
 * lk.global.supplychain.*} classes plus {@code persistence.xml}/{@code
 * beans.xml} — it does NOT automatically include this module's runtime
 * dependencies the way the real EAR build does (the EAR plugin bundles
 * {@code hibernate-core} and {@code mysql-connector-j} into its {@code
 * /lib} folder; a plain ShrinkWrap {@code JavaArchive} does not).
 * <p>
 * Without those jars on the deployment's classpath, {@code
 * AdminSeeder}'s {@code @PostConstruct} — the first bean to touch the
 * {@code EntityManager} on startup — fails with:
 * <pre>
 * java.lang.IllegalStateException: Unable to retrieve EntityManagerFactory
 * for unitName SupplyChainPU
 * </pre>
 * because {@code persistence.xml} names {@code
 * org.hibernate.jpa.HibernatePersistenceProvider} as the provider, and
 * that class simply isn't present in the deployed archive. Payara does
 * not ship Hibernate itself (it defaults to EclipseLink), so there's no
 * container-provided fallback.
 * <p>
 * {@code JavaArchive} (unlike {@code WebArchive}/{@code EnterpriseArchive})
 * has no {@code /lib} folder in the JAR spec, so ShrinkWrap doesn't give it
 * {@code addAsLibraries(...)}. Instead, this resolves this module's actual
 * compile+runtime Maven dependencies (reading {@code pom.xml} directly, so
 * this can't silently drift from what a real build produces) and merges
 * each resolved jar's classes directly into this archive — flattening them
 * in, the same net effect the EAR plugin's {@code /lib} folder has in
 * production, just achieved differently since a plain JAR has nowhere to
 * put separate library jars.
 */
final class TestDeployments {

    private TestDeployments() {
    }

    static JavaArchive supplyChainEjbArchive() {
        JavaArchive archive = ShrinkWrap.create(JavaArchive.class)
                .addPackages(true, "lk.global.supplychain")
                .addAsManifestResource("META-INF/persistence.xml", "persistence.xml")
                .addAsManifestResource("beans.xml");

        File[] dependencyJars = Maven.resolver()
                .loadPomFromFile("pom.xml")
                .importCompileAndRuntimeDependencies()
                .resolve()
                .withTransitivity()
                .asFile();

        for (File jar : dependencyJars) {
            archive.merge(
                    ShrinkWrap.createFromZipFile(JavaArchive.class, jar),
                    // Skip each dependency jar's own manifest/signature
                    // files so they don't collide with this archive's own
                    // META-INF/MANIFEST.MF or trip a signed-jar check.
                    Filters.exclude(".*META-INF/(MANIFEST\\.MF|.*\\.SF|.*\\.RSA|.*\\.DSA)$")
            );
        }

        return archive;
    }
}