package com.acme.store.service;

import com.acme.store.model.Order;
import com.acme.store.model.Payment;
import com.acme.store.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository payments;
    private final AuditService auditService;   // cross-cutting write into the shared audit_log

    public PaymentService(PaymentRepository payments, AuditService auditService) {
        this.payments = payments;
        this.auditService = auditService;
    }

    /** Authorize + capture a charge for an order. */
    @Transactional
    public Payment charge(Order order, BigDecimal amount) {
        Payment p = new Payment();
        p.setOrder(order);
        p.setAmount(amount);
        p.setStatus("CAPTURED");
        Payment saved = payments.save(p);
        auditService.record("PAYMENT_CAPTURED", "Payment", saved.getId(),
            "order " + order.getId() + " amount " + amount);
        log.info("charged {} for order {}", amount, order.getId());
        return saved;
    }
}
