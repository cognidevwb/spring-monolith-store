package com.acme.store.service;

import com.acme.store.model.Product;
import com.acme.store.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    public Product require(Long id) {
        return products.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("no product " + id));
    }

    /** Reserve stock for an order line. Throws if insufficient. */
    @Transactional
    public void decrementStock(Long productId, int quantity) {
        Product p = require(productId);
        if (p.getStockQuantity() < quantity) {
            throw new IllegalStateException("out of stock for product " + productId);
        }
        p.setStockQuantity(p.getStockQuantity() - quantity);
        products.save(p);
        log.info("decremented {} units of product {}", quantity, productId);
    }
}
