package com.acme.store.service;

import com.acme.store.exception.ResourceNotFoundException;
import com.acme.store.model.Order;
import com.acme.store.model.Shipment;
import com.acme.store.repository.ShipmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Shipping context. Created inline by {@link OrderService} at the end of
 * checkout (same transaction, again), and on dispatch it calls {@link
 * NotificationService} DIRECTLY to email the customer — reading the
 * address straight off the order's {@link com.acme.store.model.Customer}
 * entity, a three-context reach (shipping -> ordering -> customer) that
 * costs nothing while everything is one process and one schema.
 */
@Service
public class ShippingService {

    private static final Logger log = LoggerFactory.getLogger(ShippingService.class);

    private final ShipmentRepository shipments;
    private final NotificationService notificationService; // cross-context call: shipping -> notification
    private final AuditService auditService;               // cross-cutting write

    public ShippingService(ShipmentRepository shipments,
                           NotificationService notificationService,
                           AuditService auditService) {
        this.shipments = shipments;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    /** Called by ordering inside the checkout transaction. */
    @Transactional
    public Shipment createShipmentFor(Order order, String warehouseCode) {
        Shipment shipment = new Shipment();
        shipment.setOrder(order);
        shipment.setWarehouseCode(warehouseCode != null ? warehouseCode : "MAIN");
        shipment.setCarrier("ACME-GROUND");
        shipment.setStatus("PREPARING");
        Shipment saved = shipments.save(shipment);

        auditService.record("SHIPMENT_CREATED", "Shipment", saved.getId(),
            "shipment for order " + order.getId() + " from " + saved.getWarehouseCode());
        log.info("created shipment {} for order {} from warehouse {}",
            saved.getId(), order.getId(), saved.getWarehouseCode());
        return saved;
    }

    /** Mark a shipment dispatched and email the customer inline. */
    @Transactional
    public Shipment dispatch(Long shipmentId) {
        Shipment shipment = shipments.findById(shipmentId)
            .orElseThrow(() -> new ResourceNotFoundException("shipment", shipmentId));

        shipment.setStatus("SHIPPED");
        shipment.setShippedAt(Instant.now());
        shipment.setTrackingNumber("ACME-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
        Shipment saved = shipments.save(shipment);

        // shipping -> ordering -> customer: two joins deep to find an email address
        String email = saved.getOrder().getCustomer().getEmail();
        notificationService.sendShipmentUpdate(saved, email);

        auditService.record("SHIPMENT_DISPATCHED", "Shipment", saved.getId(),
            "order " + saved.getOrder().getId() + " tracking " + saved.getTrackingNumber());
        log.info("dispatched shipment {} tracking {}", saved.getId(), saved.getTrackingNumber());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Shipment> shipmentsForOrder(Long orderId) {
        return shipments.findByOrderId(orderId);
    }
}
