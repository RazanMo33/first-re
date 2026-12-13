# Eureka Server

Service registry. Every service registers here, and the gateway and Feign clients look up services by name.

- Port: 8761
- Dashboard: http://localhost:8761

Self preservation is turned off and eviction is fast, so a stopped service disappears from the dashboard in a few seconds. Fine for development.

## Run

    docker compose up --build eureka-server

Or without Docker: `mvn spring-boot:run`.
