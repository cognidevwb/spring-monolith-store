package com.acme.store.controller;

import com.acme.store.dto.OrderMapper;
import com.acme.store.dto.OrderSummaryDto;
import com.acme.store.model.Order;
import com.acme.store.service.OrderService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orders;
    private final OrderMapper orderMapper;

    public OrderController(OrderService orders, OrderMapper orderMapper) {
        this.orders = orders;
        this.orderMapper = orderMapper;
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

    /** The one mapped response — everything else on this API returns entities raw. */
    @GetMapping("/{id}/summary")
    public OrderSummaryDto summary(@PathVariable Long id) {
        return orderMapper.toSummary(orders.require(id));
    }

    public record PlaceOrderRequest(Long customerId, Map<Long, Integer> items) {}
}
