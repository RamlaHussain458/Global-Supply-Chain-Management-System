package lk.global.supplychain.util;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.security.enterprise.identitystore.Pbkdf2PasswordHash;

import java.util.HashMap;
import java.util.Map;

@ApplicationScoped
public class PasswordUtil {

    @Inject
    private Pbkdf2PasswordHash pbkdf2PasswordHash;

    private void init() {
        Map<String, String> params = new HashMap<>();
        params.put("Pbkdf2PasswordHash.Iterations", "3072");
        params.put("Pbkdf2PasswordHash.Algorithm", "PBKDF2WithHmacSHA256");
        pbkdf2PasswordHash.initialize(params);
    }

    public String hash(String plainPassword) {
        init();
        return pbkdf2PasswordHash.generate(plainPassword.toCharArray());
    }

    public boolean verify(String plainPassword, String storedHash) {
        init();
        return pbkdf2PasswordHash.verify(plainPassword.toCharArray(), storedHash);
    }
}