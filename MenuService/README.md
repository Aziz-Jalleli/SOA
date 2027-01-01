# MenuService

Standalone Spring Boot service for menu CRUD and asynchronous order menu validation.

- Port: `8087` (Eureka name `MenuService`)
- Database: PostgreSQL database `dbmenu` (`CREATE DATABASE dbmenu;`, then configure credentials in `src/main/resources/application.yml`)
- Kafka topics: `menu-validation-requests` and `menu-validation-results`
- Start with `mvn spring-boot:run` from this directory.

The existing menu API paths remain available through the gateway:

| Method | Path | Description |
|---|---|---|
| POST | `/restaurants/{restaurantId}/menus` | Create a menu |
| GET | `/restaurants/{restaurantId}/menus` | List a restaurant's menus |
| GET | `/restaurants/{restaurantId}/menus/{menuId}` | Get a menu |
| PUT | `/restaurants/{restaurantId}/menus/{menuId}` | Update a menu |
| DELETE | `/restaurants/{restaurantId}/menus/{menuId}` | Delete a menu |

Order validation stays asynchronous: OrderService publishes `order-topic`; RestaurantService validates the restaurant and requests menu validation over Kafka; MenuService checks its own database and returns a result; RestaurantService publishes the existing `order-response-topic` response to OrderService.
