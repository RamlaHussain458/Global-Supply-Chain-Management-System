package lk.global.supplychain.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "inventory_items")
@NamedQueries({
        @NamedQuery(name = "InventoryItem.findBySku", query = "SELECT i FROM InventoryItem i WHERE i.sku = :sku"),
        @NamedQuery(name = "InventoryItem.findLowStock", query = "SELECT i FROM InventoryItem i WHERE i.quantityOnHand < i.reorderLevel"),
        @NamedQuery(name = "InventoryItem.findAll", query = "SELECT i FROM InventoryItem i ORDER BY i.name")
})
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String sku;

    private String name;
    private int quantityOnHand;
    private int reorderLevel;

    // Unit sell price — customer-facing, distinct from a shipment's
    // customs declaredValue (which is the whole shipment's assessed value
    // for duty purposes, not a per-item price).
    private double unitPrice;

    @ManyToOne
    private Vendor vendor;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getQuantityOnHand() {
        return quantityOnHand;
    }

    public void setQuantityOnHand(int quantityOnHand) {
        this.quantityOnHand = quantityOnHand;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    public Vendor getVendor() {
        return vendor;
    }

    public void setVendor(Vendor vendor) {
        this.vendor = vendor;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }
}