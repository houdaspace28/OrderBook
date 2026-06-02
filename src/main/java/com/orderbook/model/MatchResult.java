package com.orderbook.model;

import java.util.List;

public record MatchResult(
        Order incomingOrder,
        List<Trade> trades
) {
    public boolean hasTrades() {
        return !trades.isEmpty();
    }

    public boolean isFullyFilled() {
        return incomingOrder.getStatus() == OrderStatus.FILLED;
    }
}
