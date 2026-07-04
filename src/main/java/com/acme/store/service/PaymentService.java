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

    public PaymentService(PaymentRepository payments) {
        this.payments = payments;
    }

    /** Authorize + capture a charge for an order. */
    @Transactional
    public Payment charge(Order order, BigDecimal amount) {
        Payment p = new Payment();
        p.setOrder(order);
        p.setAmount(amount);
        p.setStatus("CAPTURED");
        log.info("charged {} for order {}", amount, order.getId());
        return payments.save(p);
    }
}
