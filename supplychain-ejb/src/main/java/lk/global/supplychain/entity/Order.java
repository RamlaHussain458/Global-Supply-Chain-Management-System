package lk.global.supplychain.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "orders")
@NamedQueries({
        @NamedQuery(name = "Order.findAll", query = "SELECT o FROM Order o ORDER BY o.createdAt DESC"),
        @NamedQuery(name = "Order.findByCustomer",
                query = "SELECT o FROM Order o WHERE o.customer.id = :customerId ORDER BY o.createdAt DESC")
})
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String orderRef;

    @ManyToOne
    private Shipment shipment;

    // who placed this order — the row-level ownership check that scopes a
    // CUSTOMER's view to only their own orders/shipments.
    @ManyToOne
    private User customer;

    private int quantity;

    // Snapshot of the product's unit price at the moment of ordering, so a
    // later price change on the catalog item doesn't rewrite history for
    // orders already placed. This is the customer's own order price — not
    // to be confused with Shipment.declaredValue, which is the customs
    // valuation of an entire shipment's contents, not any one order.
    private double unitPrice;
    private double totalPrice;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOrderRef() {
        return orderRef;
    }

    public void setOrderRef(String orderRef) {
        this.orderRef = orderRef;
    }

    public Shipment getShipment() {
        return shipment;
    }

    public void setShipment(Shipment shipment) {
        this.shipment = shipment;
    }

    public User getCustomer() {
        return customer;
    }

    public void setCustomer(User customer) {
        this.customer = customer;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(double totalPrice) {
        this.totalPrice = totalPrice;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}