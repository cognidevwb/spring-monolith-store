package com.acme.store.service;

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
 * #placeOrder} runs as ONE database transaction that reaches into four
 * other contexts: it validates the {@link CustomerService customer},
 * decrements {@link ProductService catalog} stock, captures a {@link
 * PaymentService payment}, and fires a {@link NotificationService}
 * email. Because it is a single @Transactional unit, a failure anywhere
 * rolls everything back for free.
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

    public OrderService(OrderRepository orders,
                        ProductRepository products,
                        CustomerService customerService,
                        ProductService productService,
                        PaymentService paymentService,
                        NotificationService notificationService) {
        this.orders = orders;
        this.products = products;
        this.customerService = customerService;
        this.productService = productService;
        this.paymentService = paymentService;
        this.notificationService = notificationService;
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
        for (Map.Entry<Long, Integer> entry : items.entrySet()) {
            Product product = productService.require(entry.getKey());
            int qty = entry.getValue();

            // cross-context write into the catalog tables — same transaction
            productService.decrementStock(product.getId(), qty);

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

        // inline side-effect — should be an async event after decomposition
        notificationService.sendOrderConfirmation(saved, customer.getEmail());

        log.info("placed order {} for customer {} total {}", saved.getId(), customerId, total);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Order> ordersForCustomer(Long customerId) {
        return orders.findByCustomerId(customerId);
    }
}
