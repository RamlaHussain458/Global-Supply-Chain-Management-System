package lk.global.supplychain.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class JwtSupportTest {

    @Test
    void generatedTokenVerifiesAndCarriesExpectedClaims() {
        String token = JwtSupport.generate("alice@example.com", Set.of("ADMIN", "COORDINATOR"));

        DecodedJWT decoded = JwtSupport.verify(token);

        assertEquals("alice@example.com", decoded.getSubject());
        String rolesClaim = decoded.getClaim("roles").asString();
        assertTrue(rolesClaim.contains("ADMIN"));
        assertTrue(rolesClaim.contains("COORDINATOR"));
    }

    @Test
    void tokenHasAnExpiryInTheFuture() {
        String token = JwtSupport.generate("bob@example.com", Set.of("VENDOR_REP"));
        DecodedJWT decoded = JwtSupport.verify(token);
        assertTrue(decoded.getExpiresAt().after(new Date()));
    }

    @Test
    void expiredTokenIsRejected() {

        String expiredToken = JWT.create()
                .withSubject("carol@example.com")
                .withClaim("roles", "CUSTOMS_AGENT")
                .withExpiresAt(new Date(System.currentTimeMillis() - 60_000))
                .sign(Algorithm.HMAC256("6cead484f779836d5f0dad443506df433f187269c9bc6cac71d96007110f47aa"));

        assertThrows(JWTVerificationException.class, () -> JwtSupport.verify(expiredToken));
    }

    @Test
    void tamperedPayloadFailsVerification() {
        String token = JwtSupport.generate("alice@example.com", Set.of("ADMIN"));
        String tampered = token.substring(0, token.length() - 4) + "abcd";
        assertThrows(JWTVerificationException.class, () -> JwtSupport.verify(tampered));
    }

    @Test
    void tokenSignedWithADifferentSecretIsRejected() {
        String forged = JWT.create()
                .withSubject("attacker@example.com")
                .withClaim("roles", "ADMIN")
                .withExpiresAt(new Date(System.currentTimeMillis() + 900_000))
                .sign(Algorithm.HMAC256("wrong-secret-guessed-by-attacker"));

        assertThrows(JWTVerificationException.class, () -> JwtSupport.verify(forged));
    }

    @Test
    void malformedTokenStringIsRejected() {
        assertThrows(Exception.class, () -> JwtSupport.verify("not-a-real-jwt"));
    }
}
