package lk.global.supplychain.security;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.security.enterprise.credential.Credential;
import jakarta.security.enterprise.credential.UsernamePasswordCredential;
import jakarta.security.enterprise.identitystore.CredentialValidationResult;
import jakarta.security.enterprise.identitystore.IdentityStore;
import lk.global.supplychain.ejb.UserService;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.util.PasswordUtil;

import java.util.HashSet;
import java.util.Set;

@ApplicationScoped
public class AppIdentityStore implements IdentityStore {

    @EJB
    private UserService  userService;

    @Inject
    private PasswordUtil passwordUtil;

    @Override
    public CredentialValidationResult validate(Credential credential) {

        if (credential instanceof UsernamePasswordCredential) {
            UsernamePasswordCredential upc = (UsernamePasswordCredential) credential;

            User user = userService.findByEmail(upc.getCaller());
            if (user == null) {
                return CredentialValidationResult.INVALID_RESULT;
            }
            if (!passwordUtil.verify(new String(upc.getPassword().getValue()), user.getPassword())) {
                return CredentialValidationResult.INVALID_RESULT;
            }
            Set<String> roles = new HashSet<>(user.getRoles());
        }

        return IdentityStore.super.validate(credential);
    }
}
