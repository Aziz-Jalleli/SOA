# ConfigService

Spring Cloud Config Server on port `9999`. It uses the native profile to read per-service YAML files from `src/main/resources/configg-properties`.

Start ConfigService before the other applications. Service configuration is available at, for example, `http://localhost:9999/RestaurantService/default` and `http://localhost:9999/CustomerService/default`.

The sample search location `file:///classpath://...` mixes filesystem and classpath syntax. Since the files are packaged in this project, the correct location is `classpath:/configg-properties`.
