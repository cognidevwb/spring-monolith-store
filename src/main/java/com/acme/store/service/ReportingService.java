package com.acme.store.service;

import com.acme.store.model.Customer;
import com.acme.store.model.Order;
import com.acme.store.model.OrderLine;
import com.acme.store.model.Payment;
import com.acme.store.repository.CustomerRepository;
import com.acme.store.repository.InventoryItemRepository;
import com.acme.store.repository.OrderRepository;
import com.acme.store.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The god-service. Injects FOUR other domains' repositories and joins
 * them freely in memory: ordering + payment + customer + inventory,
 * plus catalog data reached through the order lines. Nobody owns
 * reporting, so reporting owns everybody. It works only because every
 * table sits in one schema — after decomposition this whole class has
 * to become either an analytics read-model fed by events, or four API
 * fan-out calls with caching. It is the single strongest signal that
 * the domains were never really separate.
 *
 * (It also loads entire tables and aggregates with streams. Fine on the
 * demo dataset; a different kind of incident in production.)
 */
@Service
public class ReportingService {

    private static final Logger log = LoggerFactory.getLogger(ReportingService.class);

    private final OrderRepository orders;               // reporting -> ordering
    private final PaymentRepository payments;           // reporting -> payment
    private final CustomerRepository customers;         // reporting -> customer
    private final InventoryItemRepository inventory;    // reporting -> inventory

    public ReportingService(OrderRepository orders,
                            PaymentRepository payments,
                            CustomerRepository customers,
                            InventoryItemRepository inventory) {
        this.orders = orders;
        this.payments = payments;
        this.customers = customers;
        this.inventory = inventory;
    }

    /** Gross sales per calendar day (UTC), over every order ever placed. */
    @Transactional(readOnly = true)
    public List<SalesByDay> salesByDay() {
        Map<LocalDate, BigDecimal> totals = new HashMap<>();
        Map<LocalDate, Long> counts = new HashMap<>();
        for (Order order : orders.findAll()) {
            LocalDate day = order.getPlacedAt().atZone(ZoneOffset.UTC).toLocalDate();
            totals.merge(day, order.getTotalAmount(), BigDecimal::add);
            counts.merge(day, 1L, Long::sum);
        }
        List<SalesByDay> report = new ArrayList<>();
        totals.forEach((day, total) -> report.add(new SalesByDay(day, counts.get(day), total)));
        report.sort(Comparator.comparing(SalesByDay::day));
        log.info("computed sales-by-day over {} days", report.size());
        return report;
    }

    /** Top products by units sold — walks every order line of every order. */
    @Transactional(readOnly = true)
    public List<TopProduct> topProducts(int limit) {
        Map<Long, TopProductAccumulator> byProduct = new HashMap<>();
        for (Order order : orders.findAll()) {
            for (OrderLine line : order.getLines()) {
                // reporting -> catalog, reached through ordering's lines
                byProduct.computeIfAbsent(line.getProduct().getId(),
                        id -> new TopProductAccumulator(line.getProduct().getSku(), line.getProduct().getName()))
                    .add(line.getQuantity(),
                        line.getUnitPrice().multiply(BigDecimal.valueOf(line.getQuantity())));
            }
        }
        return byProduct.entrySet().stream()
            .map(e -> new TopProduct(e.getKey(), e.getValue().sku, e.getValue().name,
                e.getValue().unitsSold, e.getValue().revenue))
            .sorted(Comparator.comparingLong(TopProduct::unitsSold).reversed())
            .limit(limit)
            .toList();
    }

    /** Lifetime value per customer: captured payments joined to orders joined to customers. */
    @Transactional(readOnly = true)
    public List<CustomerLifetimeValue> customerLifetimeValue() {
        Map<Long, BigDecimal> capturedByCustomer = new HashMap<>();
        for (Payment payment : payments.findAll()) {
            if (!"CAPTURED".equals(payment.getStatus())) {
                continue;
            }
            // reporting -> payment -> ordering -> customer, one entity graph walk
            Long customerId = payment.getOrder().getCustomer().getId();
            capturedByCustomer.merge(customerId, payment.getAmount(), BigDecimal::add);
        }
        List<CustomerLifetimeValue> report = new ArrayList<>();
        for (Customer customer : customers.findAll()) {
            BigDecimal lifetime = capturedByCustomer.getOrDefault(customer.getId(), BigDecimal.ZERO);
            report.add(new CustomerLifetimeValue(
                customer.getId(), customer.getName(), customer.getEmail(),
                orders.findByCustomerId(customer.getId()).size(), lifetime));
        }
        report.sort(Comparator.comparing(CustomerLifetimeValue::lifetimeValue).reversed());
        return report;
    }

    /** Inventory valuation: warehouse stock priced with catalog prices via the shared FK. */
    @Transactional(readOnly = true)
    public BigDecimal inventoryValuation() {
        return inventory.findAll().stream()
            .map(item -> item.getProduct().getPrice()
                .multiply(BigDecimal.valueOf(item.getQuantityOnHand())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record SalesByDay(LocalDate day, long orderCount, BigDecimal grossSales) {}
    public record TopProduct(Long productId, String sku, String name, long unitsSold, BigDecimal revenue) {}
    public record CustomerLifetimeValue(Long customerId, String name, String email,
                                        int orderCount, BigDecimal lifetimeValue) {}

    private static final class TopProductAccumulator {
        final String sku;
        final String name;
        long unitsSold;
        BigDecimal revenue = BigDecimal.ZERO;

        TopProductAccumulator(String sku, String name) {
            this.sku = sku;
            this.name = name;
        }

        void add(long units, BigDecimal amount) {
            unitsSold += units;
            revenue = revenue.add(amount);
        }
    }
}
