package com.acme.store.model;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * A physical shipment for an order. Owns the shipping context, but
 * carries a cross-context FK to {@link Order} in the ordering context
 * and a warehouse code that only means something to the inventory
 * context. Created inline inside the checkout transaction today.
 */
@Entity
@Table(name = "shipment")
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // cross-context FK: shipping -> ordering
    @ManyToOne(optional = false)
    @JoinColumn(name = "order_id")
    private Order order;

    // cross-context reference: shipping -> inventory (warehouse it ships from)
    @Column(name = "warehouse_code", nullable = false)
    private String warehouseCode;

    @Column(nullable = false)
    private String carrier;

    @Column(name = "tracking_number")
    private String trackingNumber;

    @Column(nullable = false)
    private String status = "PREPARING";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "shipped_at")
    private Instant shippedAt;

    public Long getId() { return id; }
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public String getWarehouseCode() { return warehouseCode; }
    public void setWarehouseCode(String warehouseCode) { this.warehouseCode = warehouseCode; }
    public String getCarrier() { return carrier; }
    public void setCarrier(String carrier) { this.carrier = carrier; }
    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getShippedAt() { return shippedAt; }
    public void setShippedAt(Instant shippedAt) { this.shippedAt = shippedAt; }
}
