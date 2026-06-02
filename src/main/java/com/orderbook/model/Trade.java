package com.orderbook.model;

import java.math.BigDecimal;
import java.time.Instant;

public record Trade(
        long id,
        String symbol,
        long buyOrderId,
        long sellOrderId,
        BigDecimal price,
        BigDecimal quantity,
        Instant executedAt
) {
    public BigDecimal getValue() {
        return price.multiply(quantity);
    }
}
