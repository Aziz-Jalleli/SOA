# BiteRoute frontend

React and Vite food delivery interface with custom Three.js food scenes. It includes restaurant search and filters, menu browsing, a shopping bag, checkout, payment requests and delivery tracking.

## Start locally

Install Node.js 20.19+ or 22.12+ and run these commands from the project root.

```powershell
Set-Location frontend
npm.cmd install
npm.cmd run dev
```

Open http://localhost:5173. The frontend starts with a labeled preview catalog. Preview items can be explored and added to the bag. Placing an order requires a live catalog and a signed-in account.

## Keycloak

Start your existing Keycloak container on port 7080. In the `food-delivery` realm, open **Clients**, select **Import client**, and upload `keycloak/food-web-client.json` from the project root. Save the client. New imports of `food-delivery-realm.json` already include it.

The client uses authorization code flow with PKCE and allows redirects to `http://localhost:5173/*`. Open the frontend using `localhost` for sign-in.

Create a Keycloak user with the `customer` realm role. Create the corresponding customer record using an admin token and `POST /customers` through the Gateway. Configure the administrator managed `customer_id` user attribute in Keycloak to match that record's ID. Sign out and back in after changing the attribute or roles.

An admin account can also sign in and enter a customer ID during checkout or tracking. The frontend does not create Keycloak users.

## Role workspaces

After sign-in, the frontend reads the Keycloak realm roles in the access token and shows the matching workspace navigation.

- `customer` gets restaurant discovery, checkout, a server-backed order history, order cancellation, payment requests, delivery tracking and confirmation, and profile editing. The token needs a `customer_id` claim matching the CustomerService record.
- `restaurant` gets its scoped kitchen ticket queue with accept, preparation, ready, pickup, and cancel actions, plus menu management for its restaurant. The token needs a `restaurant_id` claim matching the restaurant ID.
- `courier` gets deliveries assigned to the courier and can mark them picked up, delivered, or canceled. The token needs a `courier_cin` claim matching the courier record.
- `admin` gets customer, restaurant, menu, and courier management, all-order and payment lists, order/saga lookup, payment status updates, and all-ticket and delivery views.

The Gateway checks the restaurant and courier identity claims for their scoped operations. Assign the corresponding realm roles and user attributes in Keycloak, then sign out and back in so the access token contains them. Add the `customer_id`, `restaurant_id`, and `courier_cin` protocol mappers to the `food-web` client. The updated `keycloak/food-delivery-realm.json` contains these mappers for new realm imports. CustomerService records and Keycloak accounts are separate. Create login accounts in Keycloak and set each relevant user attribute to the matching record ID or courier CIN.

## Connect the services

Start ConfigService, Eureka, Gateway, CustomerService, RestaurantService, MenuService, OrderService, DeliveryService and PaymentService. The order workflow also uses KitchenService, CourtierService and Kafka. The Gateway must be reachable on port 9090.

Vite proxies `/api` requests to `http://localhost:9090`. Copy `.env.example` to `.env.local` to override the Keycloak URL, realm, client or API base. For a production deployment, configure your web server to proxy the API and register its exact origin and redirect URI in Keycloak.

**My orders** loads order history from CustomerService, with browser storage used only to retain the current session's selection. Tracking includes order, payment and delivery status. Payment requests use the existing demo PaymentService, which records `PENDING` requests and does not process a real card or wallet transaction.

## Build

```powershell
npm.cmd run build
```

The production output is written to `dist/`.
