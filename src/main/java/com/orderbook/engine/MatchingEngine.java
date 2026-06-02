package com.orderbook.engine;

import com.orderbook.model.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

public class MatchingEngine {

    private final OrderBook book;
    private final ReentrantLock lock = new ReentrantLock();
    private final AtomicLong tradeIdSequence = new AtomicLong(1);

    public MatchingEngine(OrderBook book) {
        this.book = book;
    }

    public MatchResult submit(Order incoming) {
        if (!incoming.getSymbol().equals(book.getSymbol())) {
            throw new IllegalArgumentException(
                    "Order symbol does not match engine symbol: " + incoming.getSymbol());
        }

        lock.lock();
        try {
            List<Trade> trades = new ArrayList<>();

            while (incoming.isActive() && incoming.getRemainingQuantity().compareTo(BigDecimal.ZERO) > 0) {
                Order opposite = book.peekOppositeBest(incoming.getSide());

                if (opposite == null) {
                    break;
                }

                if (!canMatch(incoming, opposite)) {
                    break;
                }

                BigDecimal tradeQty = incoming.getRemainingQuantity()
                        .min(opposite.getRemainingQuantity());
                BigDecimal tradePrice = opposite.getLimitPrice();

                long buyId = incoming.getSide() == Side.BUY ? incoming.getId() : opposite.getId();
                long sellId = incoming.getSide() == Side.SELL ? incoming.getId() : opposite.getId();

                Trade trade = new Trade(
                        tradeIdSequence.getAndIncrement(),
                        book.getSymbol(),
                        buyId,
                        sellId,
                        tradePrice,
                        tradeQty,
                        Instant.now()
                );

                trades.add(trade);

                incoming.fill(tradeQty);
                opposite.fill(tradeQty);

                if (!opposite.isActive()) {
                    book.pollOppositeBest(incoming.getSide());
                }
            }

            if (incoming.isActive() && incoming.isLimitOrder()) {
                book.addLimitOrder(incoming);
            } else if (incoming.isActive() && !incoming.isLimitOrder()) {
                incoming.cancel();
            }

            return new MatchResult(incoming, trades);
        } finally {
            lock.unlock();
        }
    }

    public boolean cancel(Order order) {
        lock.lock();
        try {
            if (order.getStatus() == OrderStatus.FILLED) {
                return false;
            }
            boolean removed = book.removeOrder(order);
            if (removed || order.isActive()) {
                order.cancel();
                return true;
            }
            return false;
        } finally {
            lock.unlock();
        }
    }

    public OrderBook getBook() {
        return book;
    }

    private boolean canMatch(Order incoming, Order resting) {
        return switch (incoming.getType()) {
            case OrderType.Market m -> true;
            case OrderType.Limit l -> {
                if (incoming.getSide() == Side.BUY) {
                    yield l.price().compareTo(resting.getLimitPrice()) >= 0;
                } else {
                    yield l.price().compareTo(resting.getLimitPrice()) <= 0;
                }
            }
        };
    }
}
