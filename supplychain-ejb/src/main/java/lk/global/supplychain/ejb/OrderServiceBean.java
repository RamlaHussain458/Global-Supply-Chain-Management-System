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

import java.util.List;

@Stateless
public class OrderServiceBean implements OrderService {

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @EJB
    private InventoryService inventoryService;

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Order placeOrder(Order order, String sku, int quantity) throws InsufficientInventoryException, ShipmentNotFoundException {

        if (order.getShipment() == null || order.getShipment().getId() == null) {
            throw new ShipmentNotFoundException("Order references a non-existent shipment");
        }

        // was: em.find(Shipment.class, order.getShipment()) — passed the whole
        // Shipment entity as the primary key argument instead of its id, which
        // throws IllegalArgumentException at runtime (find() expects a Long here).
        Shipment shipment = em.find(Shipment.class, order.getShipment().getId());
        if (shipment == null) {
            throw new ShipmentNotFoundException("Order references a non-existent shipment");
        }

        inventoryService.adjustStock(sku, -quantity);
        order.setShipment(shipment);
        order.setQuantity(quantity);
        order.setStatus(OrderStatus.PLACED);
        em.persist(order);

        return order;
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Order> listAll() {
        return em.createNamedQuery("Order.findAll", Order.class).getResultList();
    }
}