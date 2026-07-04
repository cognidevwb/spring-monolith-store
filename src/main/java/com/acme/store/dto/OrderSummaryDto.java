package com.acme.store.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * The one place the API does NOT return an entity raw. Note what it
 * flattens together: order fields, the customer's name and email
 * (customer context) and per-line product SKUs (catalog context) — a
 * response shape that quietly assumes all three domains are one query
 * away.
 */
public record OrderSummaryDto(
    Long orderId,
    String status,
    BigDecimal totalAmount,
    Instant placedAt,
    String customerName,
    String customerEmail,
    List<LineDto> lines
) {
    public record LineDto(String sku, String productName, int quantity, BigDecimal unitPrice) {}
}
