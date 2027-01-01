# DeliveryService

Delivery microservice of the **MyFood** application (Spring Boot, Eureka client, PostgreSQL, Kafka).

## Run

1. Create the PostgreSQL database `dbdelivery` (user `postgres`, password `123456`, see `application.yml`).
2. Start `service-registry` (http://localhost:8761).
3. Start Kafka on `localhost:9092` and CourtierService with at least one available courier.
4. Run `DeliveryServiceApplication` (port **8086**).

When an order requests delivery, DeliveryService creates it as `PENDING`, publishes a courier assignment request, and waits for CourtierService to reserve an available courier. It reports delivery setup as successful to OrderService only after assignment; without an available courier, setup fails. The courier becomes available again over Kafka when the delivery is delivered or canceled.

Kafka topics: `courier-assignment-requests`, `courier-assignment-results`, and `courier-availability-requests`.

## API (`/deliveries`)

| Method | Path | Description |
|--------|------|-------------|
| POST | `/deliveries` | Create a delivery (`PENDING`) |
| GET | `/deliveries?status=` | List deliveries, optional status filter |
| GET | `/deliveries/{id}` | Get by id |
| GET | `/deliveries/order/{orderId}` | Get by order |
| GET | `/deliveries/courier/{cin}` | Deliveries of a courier |
| PUT | `/deliveries/{id}/assign` | Manually assign a courier CIN |
| PUT | `/deliveries/{id}/pickup` | `ASSIGNED` -> `PICKED_UP` |
| PUT | `/deliveries/{id}/deliver` | `PICKED_UP` -> `DELIVERED` |
| PUT | `/deliveries/{id}/cancel` | Cancel (not allowed once delivered) |

Example body for `POST /deliveries`:

```json
{ "orderId": 1, "ticketId": 1, "restaurantId": 1, "consumerId": 1, "deliveryAddress": "12 Rue de Tunis" }
```

## Gateway route

```yaml
- id: DeliveryService
  uri: lb://DeliveryService
  predicates:
    - Path=/deliveries/**
```
