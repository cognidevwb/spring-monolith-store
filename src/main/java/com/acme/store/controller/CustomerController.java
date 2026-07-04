package com.acme.store.controller;

import com.acme.store.model.Customer;
import com.acme.store.service.CustomerService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customers;

    public CustomerController(CustomerService customers) {
        this.customers = customers;
    }

    @PostMapping
    public Customer register(@RequestParam String name, @RequestParam String email) {
        return customers.register(name, email);
    }

    @GetMapping("/{id}")
    public Customer get(@PathVariable Long id) {
        return customers.require(id);
    }
}
