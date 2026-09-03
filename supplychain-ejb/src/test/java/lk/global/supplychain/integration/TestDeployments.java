package lk.global.supplychain.integration;

import org.jboss.shrinkwrap.api.Filters;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.jboss.shrinkwrap.resolver.api.maven.Maven;

import java.io.File;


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
                    Filters.exclude(".*META-INF/(MANIFEST\\.MF|.*\\.SF|.*\\.RSA|.*\\.DSA)$")
            );
        }

        return archive;
    }
}