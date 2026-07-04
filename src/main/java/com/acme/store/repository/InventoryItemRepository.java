package com.acme.store.repository;

import com.acme.store.model.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {
    List<InventoryItem> findByProductId(Long productId);
    Optional<InventoryItem> findByProductIdAndWarehouseCode(Long productId, String warehouseCode);
    List<InventoryItem> findByQuantityOnHandLessThan(int threshold);
}
