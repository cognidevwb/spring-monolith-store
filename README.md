# ACME Store — Spring Boot monolith (demo)

A deliberately representative e-commerce **monolith**: one Spring Boot jar,
one PostgreSQL database, eight business domains (~40 classes) tangled
together through a shared schema, shared transactions, a shared audit
table and a god reporting service. It is the input to the
**monolith → microservices** modernization playbook.

## Why it's shaped this way

It is packaged **by technical layer** (`controller/ service/ repository/
model/`), not by domain — the realistic legacy case where business
boundaries are *implicit* and have to be recovered, not just read off the
folder tree.

The eight contexts hiding inside it:

| Context | Entity / state | Owns |
| --- | --- | --- |
| **Customer** | `Customer` | identity, contact, store credit |
| **Catalog** | `Product` | sku, price, the *legacy* `stock_quantity` |
| **Inventory** | `InventoryItem` | per-warehouse on-hand + reserved stock |
| **Ordering** | `Order`, `OrderLine` | order lifecycle + lines |
| **Payment** | `Payment` | charges against an order |
| **Shipping** | `Shipment` | dispatch, carrier, tracking |
| **Notification** | *(stateless)* | confirmation / shipment / ops email |
| **Reporting** | *(stateless)* | reads everyone else's tables |

Plus the cross-cutting furniture every real monolith accretes: a shared
`audit_log` table written by four different services, a
`@ControllerAdvice` error contract, one CORS + Jackson config for all
domains, and a nightly `@Scheduled` low-stock job living in the same
deployable as the request path.

## The seams to find

- **Cross-context foreign keys** (the joins to cut):
  `Order.customer → customer`, `OrderLine.product → product`,
  `Payment.order → orders`, `InventoryItem.product → product`,
  `Shipment.order → orders`.
- **The distributed-transaction knot:** `OrderService.placeOrder()` is **one
  `@Transactional`** spanning customer validation + catalog stock decrement
  + warehouse reservation + payment capture + shipment creation + the audit
  row + the confirmation email. When these become separate services with
  separate databases, that single transaction must become the
  **CreateOrder saga** (validate → reserve → authorize → confirm, payment
  last because a charge is hardest to compensate).
- **Stock lives in two places:** the denormalized `product.stock_quantity`
  column *and* the per-warehouse `inventory_item` rows, both updated in the
  same checkout transaction. Only the shared database keeps them honest.
- **The god service:** `ReportingService` injects the order, payment,
  customer and inventory repositories and joins them freely in memory —
  the strongest single signal that the domains were never really separate.
- **The shared audit table:** ordering, payment, inventory and shipping all
  append to one `audit_log` inside their own transactions; after the split
  it has to become an event stream.
- **The obvious first extraction:** `NotificationService` owns no tables and
  sits at the end of every flow (checkout, dispatch, the nightly low-stock
  job) — the leaf to strangle out first as an async consumer of events.

Run the workbench's **Modernize → Decompose to microservices** flow on this
project to see the contexts, the cross-cutting transaction, and the
target topology proposed against the 2026 reference architecture.
