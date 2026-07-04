package com.acme.store.exception;

/**
 * Thrown by the inventory context when a reservation cannot be covered.
 * Because checkout is one shared transaction, this single exception
 * rolls back the order, the payment and the product-table decrement in
 * one go — the free atomicity a saga has to re-earn after the split.
 */
public class InsufficientStockException extends RuntimeException {

    private final Long productId;
    private final int requested;

    public InsufficientStockException(Long productId, int requested) {
        super("insufficient stock for product " + productId + " (requested " + requested + ")");
        this.productId = productId;
        this.requested = requested;
    }

    public Long getProductId() { return productId; }
    public int getRequested() { return requested; }
}
