package com.acme.store.service;

import com.acme.store.model.Customer;
import com.acme.store.repository.CustomerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class CustomerService {

    private static final Logger log = LoggerFactory.getLogger(CustomerService.class);

    private final CustomerRepository customers;

    public CustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    public Customer register(String name, String email) {
        Customer c = new Customer();
        c.setName(name);
        c.setEmail(email);
        c.setCreditBalance(BigDecimal.ZERO);
        log.info("registering customer {}", email);
        return customers.save(c);
    }

    public Customer require(Long id) {
        return customers.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("no customer " + id));
    }

    /** Used by ordering to confirm the shopper can place an order. */
    @Transactional(readOnly = true)
    public boolean hasGoodStanding(Long customerId) {
        Customer c = require(customerId);
        return c.getCreditBalance().compareTo(BigDecimal.ZERO) >= 0;
    }
}
