package lk.global.supplychain.ejb;

import jakarta.ejb.Local;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.exception.DuplicateVendorException;


@Local
public interface UserService {
    User register(User user) throws DuplicateVendorException;
    User findByEmail(String email);
}