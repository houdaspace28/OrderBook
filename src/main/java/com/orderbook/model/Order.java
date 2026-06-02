package com.orderbook.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public class Order {

    private final long id;
    private final String symbol;
    private final Side side;
    private final OrderType type;
    private final BigDecimal quantity;
    private BigDecimal remainingQuantity;
    private OrderStatus status;
    private final String userId;
    private final Instant createdAt;

    public Order(long id, String symbol, Side side, OrderType type,
                 BigDecimal quantity, String userId) {
        this.id = id;
        this.symbol = symbol;
        this.side = side;
        this.type = type;
        this.quantity = quantity;
        this.remainingQuantity = quantity;
        this.status = OrderStatus.OPEN;
        this.userId = userId;
        this.createdAt = Instant.now();
    }

    public long getId() { return id; }
    public String getSymbol() { return symbol; }
    public Side getSide() { return side; }
    public OrderType getType() { return type; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getRemainingQuantity() { return remainingQuantity; }
    public OrderStatus getStatus() { return status; }
    public String getUserId() { return userId; }
    public Instant getCreatedAt() { return createdAt; }

    public BigDecimal getFilledQuantity() {
        return quantity.subtract(remainingQuantity);
    }

    public boolean isLimitOrder() {
        return type instanceof OrderType.Limit;
    }

    public BigDecimal getLimitPrice() {
        if (type instanceof OrderType.Limit l) {
            return l.price();
        }
        return null;
    }

    public void fill(BigDecimal amount) {
        if (amount.compareTo(remainingQuantity) > 0) {
            throw new IllegalArgumentException("Cannot fill more than remaining quantity");
        }
        this.remainingQuantity = remainingQuantity.subtract(amount);
        if (remainingQuantity.compareTo(BigDecimal.ZERO) == 0) {
            this.status = OrderStatus.FILLED;
        } else {
            this.status = OrderStatus.PARTIALLY_FILLED;
        }
    }

    public void cancel() {
        if (status == OrderStatus.FILLED) {
            throw new IllegalStateException("Cannot cancel a filled order");
        }
        this.status = OrderStatus.CANCELLED;
    }

    public boolean isActive() {
        return status == OrderStatus.OPEN || status == OrderStatus.PARTIALLY_FILLED;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Order order)) return false;
        return id == order.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
