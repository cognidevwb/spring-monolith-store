package com.acme.store.job;

import com.acme.store.model.InventoryItem;
import com.acme.store.repository.InventoryItemRepository;
import com.acme.store.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Nightly batch job living inside the SAME deployable as the request
 * path: it reads the inventory tables directly and emails ops through
 * {@link NotificationService}. Scale the monolith to three instances
 * and this fires three times — the classic reason batch work gets its
 * own service (or at least a lock) after decomposition.
 */
@Component
public class LowStockAlertJob {

    private static final Logger log = LoggerFactory.getLogger(LowStockAlertJob.class);

    private final InventoryItemRepository inventory;             // job -> inventory, repository directly
    private final NotificationService notificationService;      // job -> notification

    @Value("${store.inventory.low-stock-threshold:10}")
    private int lowStockThreshold;

    @Value("${store.inventory.ops-email:ops@acme-store.example}")
    private String opsEmail;

    public LowStockAlertJob(InventoryItemRepository inventory,
                            NotificationService notificationService) {
        this.inventory = inventory;
        this.notificationService = notificationService;
    }

    /** Every night at 02:00 server time. */
    @Scheduled(cron = "0 0 2 * * *")
    public void alertLowStock() {
        List<InventoryItem> low = inventory.findByQuantityOnHandLessThan(lowStockThreshold);
        if (low.isEmpty()) {
            log.info("low-stock sweep: nothing below {}", lowStockThreshold);
            return;
        }

        StringBuilder body = new StringBuilder("Items below the low-stock threshold of ")
            .append(lowStockThreshold).append(":\n\n");
        for (InventoryItem item : low) {
            body.append("- ").append(item.getProduct().getSku())
                .append(" (").append(item.getProduct().getName()).append(") at ")
                .append(item.getWarehouseCode())
                .append(": ").append(item.getQuantityOnHand()).append(" on hand\n");
        }

        notificationService.sendOpsAlert(opsEmail,
            "Low stock: " + low.size() + " item(s)", body.toString());
        log.info("low-stock sweep: alerted ops about {} item(s)", low.size());
    }
}
