package lk.global.supplychain.security;

import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.security.enterprise.AuthenticationException;
import jakarta.security.enterprise.AuthenticationStatus;
import jakarta.security.enterprise.authentication.mechanism.http.HttpAuthenticationMechanism;
import jakarta.security.enterprise.authentication.mechanism.http.HttpMessageContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Note: JwtSecurityContextFilter (a JAX-RS ContainerRequestFilter) now
 * independently sets the SecurityContext used by @RolesAllowed checks for
 * every REST call, so this container-level mechanism is no longer load-
 * bearing for API authorization — it's left in place because
 * notifyContainerAboutLogin(...) is still harmless/correct, and removing it
 * would be a bigger change than this fix calls for. If you want a fully
 * minimal security package later, this class and AppIdentityStore (which
 * already isn't wired into the JWT flow) are both candidates to simplify
 * away — worth a line in your critical-analysis writeup either way.
 */
@ApplicationScoped
public class JwtAuthMechanism implements HttpAuthenticationMechanism {

    public static String generateAccessToken(String email, Set<String> roles) {
        return JwtSupport.generate(email, roles);
    }

    @Override
    public AuthenticationStatus validateRequest(HttpServletRequest request, HttpServletResponse response,
                                                HttpMessageContext httpMessageContext) throws AuthenticationException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return httpMessageContext.doNothing();
        }
        try {
            String token = header.substring(7);
            DecodedJWT decoded = JwtSupport.verify(token);
            String email = decoded.getSubject();
            Set<String> roles = new HashSet<>(Arrays.asList(decoded.getClaim("roles").asString().split(",")));
            return httpMessageContext.notifyContainerAboutLogin(email, roles);
        } catch (Exception e) {
            return httpMessageContext.responseUnauthorized();
        }
    }
}