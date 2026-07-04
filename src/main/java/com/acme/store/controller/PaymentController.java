package com.acme.store.controller;

import com.acme.store.model.Payment;
import com.acme.store.repository.PaymentRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentRepository payments;

    public PaymentController(PaymentRepository payments) {
        this.payments = payments;
    }

    @GetMapping
    public List<Payment> forOrder(@RequestParam Long orderId) {
        return payments.findByOrderId(orderId);
    }
}
