package com.acme.store.controller;

import com.acme.store.model.Product;
import com.acme.store.service.ProductService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService products;

    public ProductController(ProductService products) {
        this.products = products;
    }

    @GetMapping("/{id}")
    public Product get(@PathVariable Long id) {
        return products.require(id);
    }
}
