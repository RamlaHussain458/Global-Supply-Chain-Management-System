package lk.global.supplychain.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "shipments")
@NamedQueries({
        @NamedQuery(name = "Shipment.findByRef", query = "SELECT s FROM Shipment s WHERE s.shipmentRef = :ref"),
        @NamedQuery(name = "Shipment.findDelayed",
                query = "SELECT s FROM Shipment s WHERE s.status = 'IN_TRANSIT' AND s.customsDeadline < :now"),
        @NamedQuery(name = "Shipment.findByVendor", query = "SELECT s FROM Shipment s WHERE s.vendor = :vendor"),
        @NamedQuery(name = "Shipment.findAll", query = "SELECT s FROM Shipment s ORDER BY s.createdAt DESC")
})
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String shipmentRef;

    private String origin;
    private String destination;

    @Enumerated(EnumType.STRING)
    private ShipmentStatus status;

    private Instant customsDeadline;
    private Instant createdAt = Instant.now();

    @ManyToOne
    private Vendor vendor;

    @ManyToOne
    private User coordinator;

    private String hsCode;        //Harmonized System code (classifies the goods for customs)
    private double declaredValue; //declared valu of the shipment contents,for duty/tax assessment

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getShipmentRef() {
        return shipmentRef;
    }

    public void setShipmentRef(String shipmentRef) {
        this.shipmentRef = shipmentRef;
    }

    public String getOrigin() {
        return origin;
    }

    public void setOrigin(String origin) {
        this.origin = origin;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public ShipmentStatus getStatus() {
        return status;
    }

    public void setStatus(ShipmentStatus status) {
        this.status = status;
    }

    public Instant getCustomsDeadline() {
        return customsDeadline;
    }

    public void setCustomsDeadline(Instant customsDeadline) {
        this.customsDeadline = customsDeadline;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Vendor getVendor() {
        return vendor;
    }

    public void setVendor(Vendor vendor) {
        this.vendor = vendor;
    }

    public User getCoordinator() {
        return coordinator;
    }

    public void setCoordinator(User coordinator) {
        this.coordinator = coordinator;
    }

    public String getHsCode() {
        return hsCode;
    }

    public void setHsCode(String hsCode) {
        this.hsCode = hsCode;
    }

    public double getDeclaredValue() {
        return declaredValue;
    }

    public void setDeclaredValue(double declaredValue) {
        this.declaredValue = declaredValue;
    }
}