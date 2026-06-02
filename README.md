# OrderBook

A multi-threaded order matching engine written in Java 17. Implements limit and market orders with FIFO and price-time priority matching, similar in concept to the engine running at the core of a financial exchange.

## Tech stack

- Java 17 (sealed interfaces, records, pattern matching, switch expressions)
- Multithreading: `ReentrantLock`, `ConcurrentHashMap`, `AtomicLong`
- Redis (via Jedis) for order and trade persistence
- SparkJava for HTTP endpoints
- Spock for BDD tests in Groovy
- Maven

## Features

- **Limit orders** that rest in the book until matched or cancelled
- **Market orders** that execute immediately at the best available price
- **Price-time priority** matching: best price first, then FIFO at each level
- **Order cancellation** with safe handling of races between cancel and match
- **Multi-symbol exchange** with isolated books per symbol
- **Concurrent order submission** safe under multi-threaded load
- **Redis persistence** for orders and recent trades (with in-memory fallback)
- **HTTP API** for placing and inspecting orders

## Architecture

```
model/     -> Order, Trade, Side, OrderType (sealed: Limit | Market), OrderStatus
engine/    -> OrderBook (price-level books), MatchingEngine, OrderRegistry, ExchangeService
store/     -> OrderStore interface, InMemoryOrderStore, RedisOrderStore
api/       -> OrderController (Spark routes)
util/      -> Json helper
```

The matching loop is protected by a `ReentrantLock` per matching engine, so each symbol's book operates serially while symbols run in parallel.

## Running locally

You need Docker (for Redis) and Java 17 with Maven.

Without Redis:

```
mvn clean package
java -jar target/orderbook-1.0-SNAPSHOT.jar
```

With Redis:

```
docker-compose up -d redis
REDIS_HOST=localhost REDIS_PORT=6379 java -jar target/orderbook-1.0-SNAPSHOT.jar
```

The API runs on port 4568 by default.

## API endpoints

### Place a limit order

```
POST /api/orders/limit
{
  "symbol": "BTC-EUR",
  "side": "BUY",
  "price": 50000,
  "quantity": 0.5,
  "userId": "alice"
}
```

### Place a market order

```
POST /api/orders/market
{
  "symbol": "BTC-EUR",
  "side": "SELL",
  "quantity": 1,
  "userId": "bob"
}
```

### Cancel an order

```
DELETE /api/orders/{id}
```

### Get an order

```
GET /api/orders/{id}
```

### Inspect the order book

```
GET /api/book/BTC-EUR
```

Returns best bid, best ask, and the aggregated depth on each side.

### List symbols

```
GET /api/symbols
```

## Tests

```
mvn test
```

The suite covers:
- Limit and market matching (full fill, partial fill, no match)
- Price improvement (incoming aggressive limits get the resting price)
- FIFO ordering at the same price level
- Cancel semantics (including the race between cancel and match)
- Multi-threaded matching of 50 concurrent buy orders against 100 resting sells
- Multi-symbol isolation (different symbols do not block each other)
- Persistence through the store

## Notes on correctness

A few design choices worth mentioning:

- The matching loop is wrapped in a single `ReentrantLock` per engine instance. This is the simplest correct approach. A production exchange would shard by symbol or use a single-writer ring buffer (LMAX-style) to get more throughput.
- Trades execute at the **resting order's price**, not the incoming order's. This is standard exchange behavior and means a buyer placing an aggressive limit at 110 against a resting sell at 100 trades at 100.
- Market orders that find no liquidity get cancelled rather than left dangling.
- Cancellation walks the book; for very large books a price-keyed index would be faster, but the current `TreeMap<Price, Deque<Order>>` is good enough for the volumes this project targets.
