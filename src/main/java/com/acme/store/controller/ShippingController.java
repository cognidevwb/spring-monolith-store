package com.acme.store.controller;

import com.acme.store.model.Shipment;
import com.acme.store.service.ShippingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shipments")
public class ShippingController {

    private final ShippingService shipping;

    public ShippingController(ShippingService shipping) {
        this.shipping = shipping;
    }

    @GetMapping
    public List<Shipment> forOrder(@RequestParam Long orderId) {
        return shipping.shipmentsForOrder(orderId);
    }

    @PostMapping("/{id}/dispatch")
    public Shipment dispatch(@PathVariable Long id) {
        return shipping.dispatch(id);
    }
}
