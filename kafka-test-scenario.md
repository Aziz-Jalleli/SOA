# BiteRoute end-to-end Postman and Kafka test scenario

## 1. Start the services

Start Kafka, PostgreSQL, Keycloak, and the application services. Import `BiteRoute SOA - Postman E2E + Kafka.postman_collection.json` into Postman. Set `keycloakUsername` and `keycloakPassword` to a Keycloak account with the `admin` realm role. The realm must contain the `food-postman` client with Direct Access Grants enabled.

The gateway requires a bearer token. Run request `00 - Get Keycloak admin token` first. The collection saves the token automatically. Keep Kafka consumers in a separate terminal because Postman HTTP requests do not consume Kafka records.

## 2. Start one Kafka monitor

In PowerShell, from `C:\kafka\kafka_2.13-4.4.0`, run:

```powershell
.\bin\windows\kafka-console-consumer.bat --bootstrap-server localhost:9092 --include "^(order-topic|order-response-topic|menu-validation-requests|menu-validation-results|kitchen-ticket-requests|kitchen-ticket-results|kitchen-ticket-accepted|kitchen-ticket-cancel-requests|kitchen-ticket-cancel-results|delivery-setup-requests|delivery-setup-results|courier-assignment-requests|courier-assignment-results|courier-availability-requests|order-canceled|delivery-events|delivery|deliveryResponse)$" --from-beginning --property print.topic=true --property print.key=true --property print.offset=true
```

Start the monitor before sending requests. `--from-beginning` shows retained history as well as new events. Omit it to watch only new events. `delivery` and `deliveryResponse` are legacy listeners still present in the source. They are not part of the current order saga. Payment currently uses HTTP and produces no Kafka event.

To include every topic in the broker instead, use `--include ".*"`. This may include Kafka's internal topics, so the application-topic expression above is easier to read.

## 3. Run the happy path in Postman

Run the `Customer and catalog` folder in order, then the numbered requests in `End-to-end order, kitchen, courier, delivery, payment`:

1. Create a customer, restaurant, menu item, and available courier. IDs are captured into collection variables.
2. Read the customer catalog to confirm restaurant/menu discovery works.
3. Place an order. This publishes `order-topic`. RestaurantService requests menu validation, MenuService replies, and RestaurantService posts the result to `order-response-topic`.
4. Poll `Read order saga` until it has `ticketId` and reaches `WAITING_FOR_KITCHEN_ACCEPTANCE`. The ticket creation flow uses `kitchen-ticket-requests` and `kitchen-ticket-results`.
5. Accept the ticket. This publishes `kitchen-ticket-accepted`.
6. Poll the saga until `deliveryId` is present and state is `COMPLETED`. Delivery creation and courier assignment use `delivery-setup-requests`, `courier-assignment-requests`, `courier-assignment-results`, `courier-availability-requests`, and `delivery-setup-results`.
7. Track delivery, mark it picked up, and confirm it delivered. Delivery completion publishes a courier availability update.
8. Request and read payment. Payment is recorded by PaymentService over HTTP. There is no Kafka payment event in this implementation.

Because Kafka processing is asynchronous, poll requests 07 and 09 again after a short wait if the IDs are not populated on the first response. Postman variables `customerId`, `restaurantId`, `menuId`, `courierCin`, `orderId`, `ticketId`, and `deliveryId` are set from successful responses.

Change the customer email and courier CIN before rerunning setup if your database enforces uniqueness. A fresh test order also needs a valid restaurant/menu pair.

## 4. Exercise cancellation events

For `order-canceled`, create another order and call `PUT /orders/{orderId}/cancel` while it is not READY, DELIVERED, or already CANCELED. This emits `order-canceled`. If a pending or assigned delivery exists, DeliveryService cancels it and emits `delivery-events`; it also emits a courier availability update when a courier had been assigned.

For the kitchen compensation events, make all couriers unavailable before creating a second order. Accept that order's kitchen ticket. Courier assignment then fails, DeliveryService reports a failed delivery setup, and OrderService requests kitchen cancellation. Expect `courier-assignment-results`, `delivery-setup-results`, `kitchen-ticket-cancel-requests`, and `kitchen-ticket-cancel-results`. Restore courier availability afterward.

To test direct delivery cancellation separately, call `PUT /deliveries/{deliveryId}/status?status=CANCELED` before pickup. This emits `delivery-events` and restores the courier's availability.

## 5. Topic guide

| Topic | Trigger |
| --- | --- |
| `order-topic` | New order created |
| `menu-validation-requests` | Restaurant asks MenuService to validate all requested menu IDs |
| `menu-validation-results` | MenuService replies with validation result |
| `order-response-topic` | RestaurantService sends the menu/restaurant availability result |
| `kitchen-ticket-requests` | Order passes validation |
| `kitchen-ticket-results` | Kitchen ticket creation result |
| `kitchen-ticket-accepted` | Kitchen accepts the ticket |
| `delivery-setup-requests` | Accepted kitchen ticket continues the saga |
| `courier-assignment-requests` | DeliveryService requests courier assignment |
| `courier-assignment-results` | CourtierService reports assignment success/failure |
| `courier-availability-requests` | Courier is reserved or released |
| `delivery-setup-results` | DeliveryService reports delivery setup outcome |
| `kitchen-ticket-cancel-requests` | Order saga compensates after delivery setup fails |
| `kitchen-ticket-cancel-results` | Kitchen reports compensation result |
| `order-canceled` | Order is canceled through OrderService |
| `delivery-events` | Delivery cancellation is published |
| `delivery`, `deliveryResponse` | Legacy delivery listeners, outside the current saga |

Restaurants, menus, customers, couriers, and payments have CRUD or HTTP operations. They do not each produce Kafka events in this implementation.
