package com.acme.store.service;

import com.acme.store.exception.ResourceNotFoundException;
import com.acme.store.model.*;
import com.acme.store.repository.OrderRepository;
import com.acme.store.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * The heart of the monolith — and the hardest seam to cut. {@link
 * #placeOrder} runs as ONE database transaction that reaches into SIX
 * other contexts: it validates the {@link CustomerService customer},
 * decrements {@link ProductService catalog} stock, reserves {@link
 * InventoryService warehouse inventory} (yes, stock lives in two
 * places), captures a {@link PaymentService payment}, creates a {@link
 * ShippingService shipment}, appends to the shared {@link AuditService
 * audit log}, and fires a {@link NotificationService} email. Because it
 * is a single @Transactional unit, a failure anywhere rolls everything
 * back for free.
 *
 * Once these become separate services with separate databases, that
 * free atomicity is gone: this method becomes the CreateOrder SAGA —
 * validate customer -> reserve stock -> authorize payment -> confirm,
 * each step a service call with an explicit compensation, payment last
 * because a charge is the hardest action to reverse.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orders;
    private final ProductRepository products;
    private final CustomerService customerService;
    private final ProductService productService;
    private final PaymentService paymentService;
    private final NotificationService notificationService;
    private final InventoryService inventoryService;
    private final ShippingService shippingService;
    private final AuditService auditService;

    public OrderService(OrderRepository orders,
                        ProductRepository products,
                        CustomerService customerService,
                        ProductService productService,
                        PaymentService paymentService,
                        NotificationService notificationService,
                        InventoryService inventoryService,
                        ShippingService shippingService,
                        AuditService auditService) {
        this.orders = orders;
        this.products = products;
        this.customerService = customerService;
        this.productService = productService;
        this.paymentService = paymentService;
        this.notificationService = notificationService;
        this.inventoryService = inventoryService;
        this.shippingService = shippingService;
        this.auditService = auditService;
    }

    /**
     * Place an order. {@code items} maps productId -> quantity.
     * One transaction spanning customer + catalog + ordering + payment.
     */
    @Transactional
    public Order placeOrder(Long customerId, Map<Long, Integer> items) {
        Customer customer = customerService.require(customerId);
        if (!customerService.hasGoodStanding(customerId)) {
            throw new IllegalStateException("customer " + customerId + " cannot order");
        }

        Order order = new Order();
        order.setCustomer(customer);

        BigDecimal total = BigDecimal.ZERO;
        String shipFromWarehouse = null;
        for (Map.Entry<Long, Integer> entry : items.entrySet()) {
            Product product = productService.require(entry.getKey());
            int qty = entry.getValue();

            // cross-context write into the catalog tables — same transaction
            productService.decrementStock(product.getId(), qty);

            // AND a second stock system: warehouse-level reservation in the
            // inventory tables, same transaction. Stock lives in two places,
            // consistent only because both sit in one database.
            String warehouse = inventoryService.reserve(product.getId(), qty);
            if (shipFromWarehouse == null) {
                shipFromWarehouse = warehouse;
            }

            OrderLine line = new OrderLine();
            line.setOrder(order);
            line.setProduct(product);
            line.setQuantity(qty);
            line.setUnitPrice(product.getPrice());
            order.getLines().add(line);

            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(qty)));
        }

        order.setTotalAmount(total);
        order.setStatus("PLACED");
        Order saved = orders.save(order);

        // cross-context write into the payment tables — same transaction
        paymentService.charge(saved, total);
        saved.setStatus("PAID");

        // cross-context write into the shipping tables — same transaction
        shippingService.createShipmentFor(saved, shipFromWarehouse);

        // cross-cutting write into the shared audit_log table
        auditService.record("ORDER_PLACED", "Order", saved.getId(),
            "customer " + customerId + " total " + total);

        // inline side-effect — should be an async event after decomposition
        notificationService.sendOrderConfirmation(saved, customer.getEmail());

        log.info("placed order {} for customer {} total {}", saved.getId(), customerId, total);
        return saved;
    }

    @Transactional(readOnly = true)
    public Order require(Long id) {
        return orders.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("order", id));
    }

    @Transactional(readOnly = true)
    public List<Order> ordersForCustomer(Long customerId) {
        return orders.findByCustomerId(customerId);
    }
}
