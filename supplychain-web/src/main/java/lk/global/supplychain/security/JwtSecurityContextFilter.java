package lk.global.supplychain.security;

import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;

import java.security.Principal;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Sets the JAX-RS SecurityContext for this request directly from the JWT's
 * claims — isUserInRole(role) just checks membership in the token's "roles"
 * claim. RolesAllowedDynamicFeature reads its role checks from exactly this
 * SecurityContext, so this is a complete, self-contained authorization
 * source: no container-level group, no web.xml <security-role>, no
 * glassfish-web.xml role-mapping property needed anywhere.
 *
 * Runs at the AUTHENTICATION filter priority so it executes before
 * RolesAllowedDynamicFeature's own filter (which runs at AUTHORIZATION).
 *
 * If the header is missing/invalid, this simply does nothing — the request
 * proceeds with the default (unauthenticated) SecurityContext, and
 * @RolesAllowed-protected endpoints correctly reject it; public endpoints
 * (register/login) are unaffected either way.
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class JwtSecurityContextFilter implements ContainerRequestFilter {

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String header = requestContext.getHeaderString("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return;
        }

        try {
            String token = header.substring(7);
            DecodedJWT decoded = JwtSupport.verify(token);

            String email = decoded.getSubject();
            Set<String> roles = new HashSet<>(Arrays.asList(decoded.getClaim("roles").asString().split(",")));

            final Principal principal = () -> email;
            final boolean wasSecure = requestContext.getSecurityContext().isSecure();

            requestContext.setSecurityContext(new SecurityContext() {
                @Override
                public Principal getUserPrincipal() {
                    return principal;
                }

                @Override
                public boolean isUserInRole(String role) {
                    return roles.contains(role);
                }

                @Override
                public boolean isSecure() {
                    return wasSecure;
                }

                @Override
                public String getAuthenticationScheme() {
                    return "Bearer";
                }
            });
        } catch (Exception e) {
            // invalid/expired token — leave the default context; protected
            // endpoints will correctly reject via @RolesAllowed.
        }
    }
}