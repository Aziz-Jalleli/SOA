# Run BiteRoute with Docker Compose

This local development setup builds the Spring services and the React frontend. Kafka stays external. Compose does not manage the broker or its configuration. The Spring services retain their existing topic declarations and may create missing topics when they start.

## Prerequisites

Use Linux containers. On Docker Desktop 4.34 or later, enable **Settings → Resources → Network → Enable host networking**, then apply and restart. Docker Desktop requires sign-in for this feature. See the [Docker host networking guide](https://docs.docker.com/engine/network/drivers/host/).

Keep your existing Kafka reachable at `localhost:9092`. Its advertised broker address must also be reachable from the containers. A broker advertising `localhost:9092` works with host networking. This setup assumes the existing local Kafka configuration used by the services.

By default, PostgreSQL must be reachable at `localhost:5432` with the databases listed in `docker/init-databases.sql`. Keycloak must be reachable at `http://localhost:7080`, with the `food-delivery` realm and `food-web` client configured. See `frontend/README.md` for Keycloak setup.

Copy `.env.example` to `.env` if you need to change the PostgreSQL credentials or Keycloak issuer. The issuer must match the `iss` claim in tokens issued to the browser.

## Start

Stop any locally running instances of the application services that use the same ports. Leave Kafka, PostgreSQL, and your existing Keycloak running.

From the project root

```powershell
docker compose config --quiet
docker compose up --build -d
docker compose ps
```

Open http://localhost:5173 for the frontend, http://localhost:9090 for the Gateway, and http://localhost:9999/RestaurantService/default for ConfigService. Eureka is at http://localhost:8761.

Follow logs with `docker compose logs -f`. To inspect a single service, use `docker compose logs -f order`.

## Optional dependencies

If you do not already have PostgreSQL, start the optional profile to create a local database server and initialize the application databases on its first run.

```powershell
docker compose --profile postgres up --build -d
```

If you do not already have Keycloak, the optional profile imports the project realm on first startup.

```powershell
docker compose --profile keycloak up --build -d
```

You can combine both profiles with `docker compose --profile postgres --profile keycloak up --build -d`. Set `KEYCLOAK_ADMIN_PASSWORD` in `.env` before using the optional Keycloak container. The optional services require ports 5432 and 7080 respectively to be free. Their data is stored in named volumes.

## Stop

```powershell
docker compose --profile postgres --profile keycloak down
```

This stops the services managed by this Compose project. Named volumes are retained. Avoid `down -v` if you want to keep their data. External Kafka, PostgreSQL, and Keycloak remain outside this project.

## Troubleshooting

- If Maven reports `Premature end of Content-Length delimited message body`, the dependency download was interrupted. Retry `docker compose build gateway`, then `docker compose build` and `docker compose up -d --no-build`. The Java build uses a shared BuildKit Maven cache and retries HTTP downloads. If interruptions continue, check the network or proxy connection. Avoid pruning the build cache during retries.
- A port conflict usually means an application is still running on the host. Stop that instance before starting its container.
- If Kafka bootstrap succeeds but consumers cannot connect, inspect the broker's advertised address. Host networking preserves access to a broker advertising localhost. Other advertised addresses must resolve from the containers.
- If a database is missing, create it on your existing PostgreSQL server using the names in `docker/init-databases.sql`. The optional profile runs the script only when its data volume is first initialized.
- A 401 from the Gateway can indicate a mismatch between the token issuer and `KEYCLOAK_ISSUER_URI`. The frontend also needs the `food-web` client.

This setup uses host networking and local development credentials. Keep it on a trusted development machine.
