# CustomerService

Customer API and workflow coordinator. It stores customer profiles and uses synchronous OpenFeign calls for catalog, order, payment, and delivery operations. Courier assignment itself stays asynchronous through the existing DeliveryService and CourtierService Kafka flow.

## Run

Create PostgreSQL database `dbcustomer`, start Eureka and the dependent services, then run `./mvnw spring-boot:run` (PowerShell: `.\mvnw.cmd spring-boot:run`) from this directory. CustomerService listens on port `8089` and is also available through Gateway at `/customers/**`.

## API

| Method | Path | Purpose |
|---|---|---|
| POST | `/customers` | Register a customer |
| GET | `/customers` | List customers |
| GET | `/customers/{customerId}` | Get a customer |
| PUT | `/customers/{customerId}` | Update a customer |
| DELETE | `/customers/{customerId}` | Delete a customer |
| GET | `/customers/{customerId}/restaurants?ville=Tunis` | Browse restaurants with their menus |
| POST | `/customers/{customerId}/orders` | Place an order |
| POST | `/customers/{customerId}/orders/{orderId}/payment` | Request payment |
| GET | `/customers/{customerId}/orders/{orderId}/payment` | Get payment request status |
| GET | `/customers/{customerId}/orders/{orderId}/delivery` | Track delivery and assigned courier |
| PUT | `/customers/{customerId}/orders/{orderId}/delivery/confirm` | Confirm delivery after pickup |

Order request body:

```json
{
  "restaurantId": 1,
  "lineItems": [{ "idMenu": 1, "quantite": 2 }],
  "deliveryInfo": { "deliveryTime": 30, "deliveryAdress": "12 Rue de Tunis" }
}
```

Payment method body: `{ "method": "CARD" }`. The included PaymentService is a request/status placeholder: it records a payment as `PENDING`; it does not charge a card or integrate a payment provider.
