package lk.global.supplychain.ejb;

import jakarta.ejb.Local;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.exception.DuplicateVendorException;

import java.util.List;
import java.util.Set;


@Local
public interface UserService {
    User register(User user) throws DuplicateVendorException;
    User findByEmail(String email);
    List<User> listAll();
    User assignRoles(Long userId, Set<String> roles, Long vendorId);
}