package lk.global.supplychain.security;

import jakarta.ws.rs.ext.Provider;
import org.glassfish.jersey.server.filter.RolesAllowedDynamicFeature;


@Provider
public class SecurityFeature extends RolesAllowedDynamicFeature {
}