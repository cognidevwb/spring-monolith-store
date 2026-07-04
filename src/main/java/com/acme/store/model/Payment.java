package com.acme.store.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * A charge against an order. Owns the payment context, but carries a
 * cross-context FK to {@link Order} in the ordering context. In the
 * monolith the order is marked PAID and this row is written in the
 * same transaction as the order itself — the distributed-transaction
 * boundary a Saga has to replace once these split apart.
 */
@Entity
@Table(name = "payment")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // cross-context FK: payment -> ordering
    @ManyToOne(optional = false)
    @JoinColumn(name = "order_id")
    private Order order;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private String status = "AUTHORIZED";

    @Column(name = "charged_at", nullable = false)
    private Instant chargedAt = Instant.now();

    public Long getId() { return id; }
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
