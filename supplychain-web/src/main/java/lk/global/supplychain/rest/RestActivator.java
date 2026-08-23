package lk.global.supplychain.rest;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

// Deliberately empty. Do NOT override getClasses()/getSingletons() here —
// per the JAX-RS spec, doing so tells Jersey "this is the complete set of
// components", which disables automatic classpath scanning for every other
// @Path resource in the app. RolesAllowedDynamicFeature is registered
// separately via SecurityFeature.java (an @Provider class), which gets
// picked up by the same auto-scanning this class relies on.
@ApplicationPath("/api")
public class RestActivator extends Application {
}