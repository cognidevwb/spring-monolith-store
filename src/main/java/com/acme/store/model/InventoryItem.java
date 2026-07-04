package com.acme.store.model;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * On-hand stock for one product in one warehouse. Owns the inventory
 * context — but note the system tracks stock in TWO places: here, per
 * warehouse, and in the denormalized {@link Product#getStockQuantity()}
 * column that ordering decrements. Both are updated in the same checkout
 * transaction today; keeping them consistent after decomposition is one
 * of the ugliest seams in the app.
 */
@Entity
@Table(name = "inventory_item",
       uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "warehouse_code"}))
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // cross-context FK: inventory -> catalog
    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(name = "warehouse_code", nullable = false)
    private String warehouseCode;

    @Column(name = "quantity_on_hand", nullable = false)
    private int quantityOnHand;

    @Column(name = "quantity_reserved", nullable = false)
    private int quantityReserved;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public String getWarehouseCode() { return warehouseCode; }
    public void setWarehouseCode(String warehouseCode) { this.warehouseCode = warehouseCode; }
    public int getQuantityOnHand() { return quantityOnHand; }
    public void setQuantityOnHand(int quantityOnHand) { this.quantityOnHand = quantityOnHand; }
    public int getQuantityReserved() { return quantityReserved; }
    public void setQuantityReserved(int quantityReserved) { this.quantityReserved = quantityReserved; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
