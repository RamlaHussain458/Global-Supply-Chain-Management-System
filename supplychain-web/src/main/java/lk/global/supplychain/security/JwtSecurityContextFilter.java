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

        }
    }
}