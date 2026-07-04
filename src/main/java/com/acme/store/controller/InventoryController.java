package com.acme.store.controller;

import com.acme.store.model.InventoryItem;
import com.acme.store.service.InventoryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventory;

    public InventoryController(InventoryService inventory) {
        this.inventory = inventory;
    }

    @GetMapping("/product/{productId}")
    public List<InventoryItem> forProduct(@PathVariable Long productId) {
        return inventory.stockForProduct(productId);
    }

    /** body: { "productId": 10, "warehouseCode": "MAIN", "delta": 50 } */
    @PostMapping("/adjust")
    public InventoryItem adjust(@RequestBody AdjustStockRequest req) {
        return inventory.adjust(req.productId(), req.warehouseCode(), req.delta());
    }

    public record AdjustStockRequest(Long productId, String warehouseCode, int delta) {}
}
