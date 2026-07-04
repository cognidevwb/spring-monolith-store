# ACME Store — Spring Boot monolith (demo)

A deliberately representative e-commerce **monolith**: one Spring Boot jar,
one PostgreSQL database, five business domains tangled together through a
shared schema and shared transactions. It is the input to the
**monolith → microservices** modernization playbook.

## Why it's shaped this way

It is packaged **by technical layer** (`controller/ service/ repository/
model/`), not by domain — the realistic legacy case where business
boundaries are *implicit* and have to be recovered, not just read off the
folder tree.

The five contexts hiding inside it:

| Context | Entity / state | Owns |
| --- | --- | --- |
| **Customer** | `Customer` | identity, contact, store credit |
| **Catalog / Inventory** | `Product` | sku, price, `stock_quantity` |
| **Ordering** | `Order`, `OrderLine` | order lifecycle + lines |
| **Payment** | `Payment` | charges against an order |
| **Notification** | *(stateless)* | order-confirmation email |

## The seams to find

- **Cross-context foreign keys** (the joins to cut):
  `Order.customer → customer`, `OrderLine.product → product`,
  `Payment.order → orders`.
- **The distributed-transaction knot:** `OrderService.placeOrder()` is **one
  `@Transactional`** spanning customer validation + stock decrement +
  payment capture + the confirmation email. When these become separate
  services with separate databases, that single transaction must become the
  **CreateOrder saga** (validate → reserve → authorize → confirm, payment
  last because a charge is hardest to compensate).
- **The obvious first extraction:** `NotificationService` owns no tables and
  sits at the end of the flow — the leaf to strangle out first as an async
  consumer of an "order placed" event.

Run the workbench's **Modernize → Decompose to microservices** flow on this
project to see the contexts, the cross-cutting transaction, and the
target topology proposed against the 2026 reference architecture.
