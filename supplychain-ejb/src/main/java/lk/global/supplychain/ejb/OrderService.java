package lk.global.supplychain.ejb;

import jakarta.ejb.Local;
import lk.global.supplychain.entity.Order;
import lk.global.supplychain.entity.User;
import lk.global.supplychain.exception.InsufficientInventoryException;
import lk.global.supplychain.exception.ShipmentNotFoundException;

import java.util.List;

@Local
public interface OrderService {
    Order placeOrder(Order order, String sku, int quantity, User customer)
            throws InsufficientInventoryException, ShipmentNotFoundException;
    List<Order> listAll();
    List<Order> listForCustomer(Long customerId);
}