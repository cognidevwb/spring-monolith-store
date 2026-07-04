package com.acme.store.controller;

import com.acme.store.model.Order;
import com.acme.store.service.OrderService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    /** body: { "customerId": 1, "items": { "10": 2, "11": 1 } } */
    @PostMapping
    public Order place(@RequestBody PlaceOrderRequest req) {
        return orders.placeOrder(req.customerId(), req.items());
    }

    @GetMapping
    public List<Order> forCustomer(@RequestParam Long customerId) {
        return orders.ordersForCustomer(customerId);
    }

    public record PlaceOrderRequest(Long customerId, Map<Long, Integer> items) {}
}
