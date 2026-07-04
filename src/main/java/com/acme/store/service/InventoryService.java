package com.acme.store.service;

import com.acme.store.exception.InsufficientStockException;
import com.acme.store.exception.ResourceNotFoundException;
import com.acme.store.model.InventoryItem;
import com.acme.store.model.Product;
import com.acme.store.repository.InventoryItemRepository;
import com.acme.store.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Warehouse-level stock. Called DIRECTLY by {@link OrderService} during
 * checkout — in the same transaction that also decrements the legacy
 * {@link Product#getStockQuantity()} column via {@link ProductService}.
 * Yes, stock lives in two places and only the shared database keeps
 * them honest. Also reaches into the catalog context ({@link
 * ProductRepository}) to resolve products, and writes the shared audit
 * log on every movement.
 */
@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryItemRepository inventory;
    private final ProductRepository products;      // cross-context read: inventory -> catalog
    private final AuditService auditService;       // cross-cutting write

    public InventoryService(InventoryItemRepository inventory,
                            ProductRepository products,
                            AuditService auditService) {
        this.inventory = inventory;
        this.products = products;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<InventoryItem> stockForProduct(Long productId) {
        return inventory.findByProductId(productId);
    }

    /**
     * Reserve stock for an order, greedily across warehouses. Returns the
     * warehouse code the bulk of the reservation came from so shipping can
     * dispatch from it — an implicit inventory->shipping contract that only
     * works because both live in one process.
     */
    @Transactional
    public String reserve(Long productId, int quantity) {
        List<InventoryItem> items = inventory.findByProductId(productId);
        int available = items.stream()
            .mapToInt(i -> i.getQuantityOnHand() - i.getQuantityReserved())
            .sum();
        if (available < quantity) {
            throw new InsufficientStockException(productId, quantity);
        }

        String primaryWarehouse = null;
        int remaining = quantity;
        for (InventoryItem item : items) {
            int free = item.getQuantityOnHand() - item.getQuantityReserved();
            if (free <= 0) {
                continue;
            }
            int take = Math.min(free, remaining);
            item.setQuantityReserved(item.getQuantityReserved() + take);
            item.setUpdatedAt(Instant.now());
            inventory.save(item);
            if (primaryWarehouse == null) {
                primaryWarehouse = item.getWarehouseCode();
            }
            remaining -= take;
            if (remaining == 0) {
                break;
            }
        }

        auditService.record("STOCK_RESERVED", "InventoryItem", productId,
            "reserved " + quantity + " units, primary warehouse " + primaryWarehouse);
        log.info("reserved {} units of product {} (primary warehouse {})",
            quantity, productId, primaryWarehouse);
        return primaryWarehouse;
    }

    /** Compensation path: release a reservation (order cancelled before dispatch). */
    @Transactional
    public void release(Long productId, int quantity) {
        int remaining = quantity;
        for (InventoryItem item : inventory.findByProductId(productId)) {
            int give = Math.min(item.getQuantityReserved(), remaining);
            if (give <= 0) {
                continue;
            }
            item.setQuantityReserved(item.getQuantityReserved() - give);
            item.setUpdatedAt(Instant.now());
            inventory.save(item);
            remaining -= give;
            if (remaining == 0) {
                break;
            }
        }
        auditService.record("STOCK_RELEASED", "InventoryItem", productId,
            "released " + (quantity - remaining) + " of " + quantity + " requested units");
        log.info("released {} units of product {}", quantity - remaining, productId);
    }

    /** Manual adjustment (cycle count, damage, goods-in). Creates the row on first receipt. */
    @Transactional
    public InventoryItem adjust(Long productId, String warehouseCode, int delta) {
        Product product = products.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("product", productId));

        InventoryItem item = inventory.findByProductIdAndWarehouseCode(productId, warehouseCode)
            .orElseGet(() -> {
                InventoryItem fresh = new InventoryItem();
                fresh.setProduct(product);
                fresh.setWarehouseCode(warehouseCode);
                return fresh;
            });

        int updated = item.getQuantityOnHand() + delta;
        if (updated < 0) {
            throw new InsufficientStockException(productId, -delta);
        }
        item.setQuantityOnHand(updated);
        item.setUpdatedAt(Instant.now());
        InventoryItem saved = inventory.save(item);

        auditService.record("STOCK_ADJUSTED", "InventoryItem", saved.getId(),
            "adjusted product " + productId + " at " + warehouseCode + " by " + delta);
        log.info("adjusted product {} at {} by {} -> {}", productId, warehouseCode, delta, updated);
        return saved;
    }
}
