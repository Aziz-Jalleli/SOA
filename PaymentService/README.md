# PaymentService

Small payment request/status service used by CustomerService. Create PostgreSQL database `dbpayment`, start Eureka, then run `./mvnw spring-boot:run` (PowerShell: `.\mvnw.cmd spring-boot:run`) from this directory. It listens on port `8088`.

`POST /payments` records one request per order with status `PENDING`; `GET /payments/order/{orderId}` reads its status. `PUT /payments/{id}/status?status=PAID` or `FAILED` supports demo status updates. This service does not charge money or connect to a payment provider.
