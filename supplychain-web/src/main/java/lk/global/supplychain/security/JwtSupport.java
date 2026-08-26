package lk.global.supplychain.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;

import java.util.Date;
import java.util.Set;

public final class JwtSupport {

//   //  TODO before any real deployment: move this to an environment variable
    // or a Payara password alias. Hardcoded here for coursework purposes.
    private static final String SECRET = "6cead484f779836d5f0dad443506df433f187269c9bc6cac71d96007110f47aa";
    private static final Algorithm ALGO = Algorithm.HMAC256(SECRET);

    private JwtSupport() {
    }

    public static String generate(String email, Set<String> roles) {
        return JWT.create()
                .withSubject(email)
                .withClaim("roles", String.join(",", roles))
                .withExpiresAt(new Date(System.currentTimeMillis() + 15 * 60 * 1000)) // 15 min
                .sign(ALGO);
    }

//    /**
//     * @throws com.auth0.jwt.exceptions.JWTVerificationException if the token
//     *         is missing, expired, or has an invalid signature.
//     */
    public static DecodedJWT verify(String token) {
        return JWT.require(ALGO).build().verify(token);
    }
}