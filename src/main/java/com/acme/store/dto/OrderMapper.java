package com.acme.store.dto;

import com.acme.store.model.Order;
import com.acme.store.model.OrderLine;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Hand-rolled mapper (no MapStruct — this codebase predates it). Walks
 * the entity graph across three contexts to build one response object,
 * which is only cheap because every join is local.
 */
@Component
public class OrderMapper {

    public OrderSummaryDto toSummary(Order order) {
        List<OrderSummaryDto.LineDto> lines = order.getLines().stream()
            .map(this::toLine)
            .toList();
        return new OrderSummaryDto(
            order.getId(),
            order.getStatus(),
            order.getTotalAmount(),
            order.getPlacedAt(),
            order.getCustomer().getName(),      // ordering -> customer
            order.getCustomer().getEmail(),
            lines
        );
    }

    private OrderSummaryDto.LineDto toLine(OrderLine line) {
        return new OrderSummaryDto.LineDto(
            line.getProduct().getSku(),         // ordering -> catalog
            line.getProduct().getName(),
            line.getQuantity(),
            line.getUnitPrice()
        );
    }
}
