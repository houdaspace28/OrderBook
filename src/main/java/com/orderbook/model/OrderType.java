package com.orderbook.model;

import java.math.BigDecimal;

public sealed interface OrderType permits OrderType.Limit, OrderType.Market {

    record Limit(BigDecimal price) implements OrderType {
        public Limit {
            if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Limit price must be positive");
            }
        }
    }

    record Market() implements OrderType {}
}
