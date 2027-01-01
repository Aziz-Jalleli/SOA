# Keycloak and Gateway

The Gateway on port `9090` validates Keycloak access tokens for issuer `http://localhost:7080/realms/food-delivery` and audience `food-api`. Your Docker mapping `7080:8080` matches this address. Set `KEYCLOAK_ISSUER_URI` if your issuer differs.

## Set up the realm

1. Start your existing Keycloak container and open http://localhost:7080.
2. In the Admin Console, create a realm using **Import** and select `food-delivery-realm.json`. If the realm already exists, configure its client and roles in the console or choose a different realm name and update the issuer.
3. Create a user, set a non temporary password under Credentials, and assign a realm role under Role mapping. Use `admin` to manage the APIs during setup.

## Role-specific frontend attributes

The updated realm JSON maps these user attributes into access-token claims for `food-web` and `food-postman`.

- A customer user needs `customer_id` set to the numeric CustomerService ID.
- A restaurant user needs `restaurant_id` set to the numeric restaurant ID.
- A courier user needs `courier_cin` set to the courier's CIN.

If `food-delivery` was imported before these mappers were added, update the `food-web` client in the existing realm. Open **Clients → food-web → Client scopes → food-web-dedicated → Configure a new mapper → By configuration → User Attribute**. Add one mapper per attribute. Set the User Attribute and Token Claim Name to the same name above, claim JSON type to String, and enable Add to access token. Then add the matching attribute to each user under **Users → user → Details → Attributes**. Sign out and back in after changing claims.
4. Start ConfigService and Gateway. Start the business services as usual.

The imported `food-postman` client enables password grants for local Postman practice. For a deployed application, use an appropriate authorization code flow with PKCE and configure redirect URIs.

## Get a token in Postman

Send `POST http://localhost:7080/realms/food-delivery/protocol/openid-connect/token` with **Body → x-www-form-urlencoded**.

| Key | Value |
|---|---|
| grant_type | password |
| client_id | food-postman |
| username | your Keycloak username |
| password | your Keycloak password |

Copy `access_token` from the response. In the request to `http://localhost:9090`, select **Authorization → Bearer Token** and paste it. Try `GET /restaurants`. An absent or invalid token returns 401. A valid token without the required role returns 403.

## Roles and customer records

Gateway requires authentication for restaurant and menu reads. Admins can manage the APIs. Courier and restaurant roles can access delivery and kitchen routes. Customer routes require `customer` or `admin`.

For a customer, create the customer record with an admin token using `POST /customers`. In Keycloak, configure a user profile attribute named `customer_id` editable only by administrators, and set it on the user to the numeric customer ID. Assign the `customer` realm role and obtain a new token. The Gateway checks this claim against `/customers/{customerId}/...`. Only admins can list or create customer records.

The Gateway enforces these rules on port `9090`. The existing business service ports remain accessible for internal calls. Keep them on a private network when deploying, or add resource server protection to each service before exposing them publicly. The Config Server also contains local database settings and should remain private.
