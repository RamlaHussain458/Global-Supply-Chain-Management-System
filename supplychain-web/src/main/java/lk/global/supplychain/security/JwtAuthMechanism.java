package lk.global.supplychain.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.security.enterprise.AuthenticationException;
import jakarta.security.enterprise.AuthenticationStatus;
import jakarta.security.enterprise.authentication.mechanism.http.HttpAuthenticationMechanism;
import jakarta.security.enterprise.authentication.mechanism.http.HttpMessageContext;
import jakarta.security.enterprise.credential.Credential;
import jakarta.security.enterprise.identitystore.CredentialValidationResult;
import jakarta.security.enterprise.identitystore.IdentityStoreHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.inject.Inject;

import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

@ApplicationScoped
public class JwtAuthMechanism implements HttpAuthenticationMechanism {

    private static final String SECRET = "change-this-to-a-real-secret-in-production";
    private static final Algorithm ALGO = Algorithm.HMAC256(SECRET);

    public static String generateAccessToken(String email, Set<String> roles) {
        return JWT.create()
                .withSubject(email)
                .withClaim("roles", String.join(",", roles))
                .withExpiresAt(new Date(System.currentTimeMillis() + 15 * 60 * 1000)) // 15 min
                .sign(ALGO);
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
            DecodedJWT decoded = JWT.require(ALGO).build().verify(token);
            String email = decoded.getSubject();
            Set<String> roles = new HashSet<>(Arrays.asList(decoded.getClaim("roles").asString().split(",")));
            return httpMessageContext.notifyContainerAboutLogin(email, roles);
        } catch (Exception e) {
            return httpMessageContext.responseUnauthorized();
        }
    }
}