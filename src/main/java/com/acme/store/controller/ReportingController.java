package com.acme.store.controller;

import com.acme.store.service.ReportingService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportingController {

    private final ReportingService reports;

    public ReportingController(ReportingService reports) {
        this.reports = reports;
    }

    @GetMapping("/sales-by-day")
    public List<ReportingService.SalesByDay> salesByDay() {
        return reports.salesByDay();
    }

    @GetMapping("/top-products")
    public List<ReportingService.TopProduct> topProducts(@RequestParam(defaultValue = "10") int limit) {
        return reports.topProducts(limit);
    }

    @GetMapping("/customer-lifetime-value")
    public List<ReportingService.CustomerLifetimeValue> customerLifetimeValue() {
        return reports.customerLifetimeValue();
    }

    @GetMapping("/inventory-valuation")
    public BigDecimal inventoryValuation() {
        return reports.inventoryValuation();
    }
}
