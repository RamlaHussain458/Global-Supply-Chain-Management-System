package lk.global.supplychain.ejb;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.Order;
import lk.global.supplychain.entity.OrderStatus;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.exception.InsufficientInventoryException;
import lk.global.supplychain.exception.ShipmentNotFoundException;

@Stateless
public class OrderServiceBean implements OrderService {

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @EJB
    private InventoryService inventoryService;

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Order placeOrder(Order order, String sku, int quantity) throws InsufficientInventoryException, ShipmentNotFoundException {

        if (order.getShipment() == null || em.find(Shipment.class, order.getShipment()).getId() == null) {
            throw new ShipmentNotFoundException("Order referneces a non-existent shipment");

        }

        inventoryService.adjustStock(sku, -quantity);
        order.setQuantity(quantity);
        order.setStatus(OrderStatus.PLACED);
        em.persist(order);

        return order;
    }
}
