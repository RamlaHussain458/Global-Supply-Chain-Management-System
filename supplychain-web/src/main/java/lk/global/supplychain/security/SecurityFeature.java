package lk.global.supplychain.security;

import jakarta.ws.rs.ext.Provider;
import org.glassfish.jersey.server.filter.RolesAllowedDynamicFeature;

// Empty subclass is intentional — @Provider makes Jersey's classpath
// scanning pick this up automatically (same mechanism that discovers
// AuthResource, ShipmentResource, etc.), which registers the inherited
// RolesAllowedDynamicFeature behaviour without touching RestActivator's
// getClasses(). See the comment in RestActivator.java for why that matters.
@Provider
public class SecurityFeature extends RolesAllowedDynamicFeature {
}