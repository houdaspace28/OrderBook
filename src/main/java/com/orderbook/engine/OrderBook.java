package com.orderbook.engine;

import com.orderbook.model.Order;
import com.orderbook.model.Side;

import java.math.BigDecimal;
import java.util.*;

public class OrderBook {

    private final String symbol;

    private final TreeMap<BigDecimal, Deque<Order>> bids;
    private final TreeMap<BigDecimal, Deque<Order>> asks;

    public OrderBook(String symbol) {
        this.symbol = symbol;
        this.bids = new TreeMap<>(Comparator.reverseOrder());
        this.asks = new TreeMap<>();
    }

    public String getSymbol() {
        return symbol;
    }

    public void addLimitOrder(Order order) {
        if (!order.isLimitOrder()) {
            throw new IllegalArgumentException("Only limit orders can rest in the book");
        }
        BigDecimal price = order.getLimitPrice();
        TreeMap<BigDecimal, Deque<Order>> book = order.getSide() == Side.BUY ? bids : asks;
        book.computeIfAbsent(price, p -> new ArrayDeque<>()).addLast(order);
    }

    public boolean removeOrder(Order order) {
        if (!order.isLimitOrder()) {
            return false;
        }
        BigDecimal price = order.getLimitPrice();
        TreeMap<BigDecimal, Deque<Order>> book = order.getSide() == Side.BUY ? bids : asks;
        Deque<Order> level = book.get(price);
        if (level == null) {
            return false;
        }
        boolean removed = level.remove(order);
        if (level.isEmpty()) {
            book.remove(price);
        }
        return removed;
    }

    public BigDecimal getBestBidPrice() {
        return bids.isEmpty() ? null : bids.firstKey();
    }

    public BigDecimal getBestAskPrice() {
        return asks.isEmpty() ? null : asks.firstKey();
    }

    public Order peekOppositeBest(Side incomingSide) {
        TreeMap<BigDecimal, Deque<Order>> opposite = incomingSide == Side.BUY ? asks : bids;
        if (opposite.isEmpty()) {
            return null;
        }
        Deque<Order> level = opposite.firstEntry().getValue();
        while (!level.isEmpty() && !level.peekFirst().isActive()) {
            level.pollFirst();
        }
        if (level.isEmpty()) {
            opposite.pollFirstEntry();
            return peekOppositeBest(incomingSide);
        }
        return level.peekFirst();
    }

    public void pollOppositeBest(Side incomingSide) {
        TreeMap<BigDecimal, Deque<Order>> opposite = incomingSide == Side.BUY ? asks : bids;
        if (opposite.isEmpty()) {
            return;
        }
        Deque<Order> level = opposite.firstEntry().getValue();
        level.pollFirst();
        if (level.isEmpty()) {
            opposite.pollFirstEntry();
        }
    }

    public int totalOrderCount() {
        int count = 0;
        for (Deque<Order> level : bids.values()) count += level.size();
        for (Deque<Order> level : asks.values()) count += level.size();
        return count;
    }

    public List<Order> getAllBids() {
        List<Order> all = new ArrayList<>();
        for (Deque<Order> level : bids.values()) all.addAll(level);
        return all;
    }

    public List<Order> getAllAsks() {
        List<Order> all = new ArrayList<>();
        for (Deque<Order> level : asks.values()) all.addAll(level);
        return all;
    }

    public Map<BigDecimal, BigDecimal> getBidDepth() {
        Map<BigDecimal, BigDecimal> depth = new LinkedHashMap<>();
        for (var entry : bids.entrySet()) {
            BigDecimal total = BigDecimal.ZERO;
            for (Order o : entry.getValue()) {
                if (o.isActive()) {
                    total = total.add(o.getRemainingQuantity());
                }
            }
            if (total.compareTo(BigDecimal.ZERO) > 0) {
                depth.put(entry.getKey(), total);
            }
        }
        return depth;
    }

    public Map<BigDecimal, BigDecimal> getAskDepth() {
        Map<BigDecimal, BigDecimal> depth = new LinkedHashMap<>();
        for (var entry : asks.entrySet()) {
            BigDecimal total = BigDecimal.ZERO;
            for (Order o : entry.getValue()) {
                if (o.isActive()) {
                    total = total.add(o.getRemainingQuantity());
                }
            }
            if (total.compareTo(BigDecimal.ZERO) > 0) {
                depth.put(entry.getKey(), total);
            }
        }
        return depth;
    }
}
