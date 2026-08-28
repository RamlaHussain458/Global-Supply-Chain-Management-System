package lk.global.supplychain.util;

import jakarta.security.enterprise.identitystore.Pbkdf2PasswordHash;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordUtilTest {

    @Mock Pbkdf2PasswordHash pbkdf2PasswordHash;

    private PasswordUtil newUtil() {
        PasswordUtil util = new PasswordUtil();
        setField(util, "pbkdf2PasswordHash", pbkdf2PasswordHash);
        return util;
    }

    @Test
    void hash_initializesParametersBeforeGenerating() {
        when(pbkdf2PasswordHash.generate("secret123".toCharArray())).thenReturn("hashed-value");

        String result = newUtil().hash("secret123");

        assertEquals("hashed-value", result);
        verify(pbkdf2PasswordHash).initialize(argThat(params ->
                "3072".equals(params.get("Pbkdf2PasswordHash.Iterations"))
                        && "PBKDF2WithHmacSHA256".equals(params.get("Pbkdf2PasswordHash.Algorithm"))));
    }

    @Test
    void verify_returnsTrueForMatchingPassword() {
        when(pbkdf2PasswordHash.verify("secret123".toCharArray(), "hashed-value")).thenReturn(true);
        assertTrue(newUtil().verify("secret123", "hashed-value"));
    }

    @Test
    void verify_returnsFalseForWrongPassword() {
        when(pbkdf2PasswordHash.verify("wrong-password".toCharArray(), "hashed-value")).thenReturn(false);
        assertFalse(newUtil().verify("wrong-password", "hashed-value"));
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
