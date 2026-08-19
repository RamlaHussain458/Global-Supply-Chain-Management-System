package lk.global.supplychain.ejb;

import jakarta.ejb.Local;
import lk.global.supplychain.entity.Order;
import lk.global.supplychain.exception.InsufficientInventoryException;
import lk.global.supplychain.exception.ShipmentNotFoundException;

@Local
public interface OrderService {
    Order placeOrder(Order order, String sku,int quantity) throws InsufficientInventoryException, ShipmentNotFoundException;
}
