# API Gateway

The only entry point for the frontend and Postman. It checks the JWT and sends each request to the right service by its Eureka name.

- Port: 8080

## Routes

| Path | Goes to |
|---|---|
| /api/auth/**, /api/members/** | member-service |
| /api/books/** | book-service |
| /api/loans/** | loan-service |
| /api/fines/** | fines-service |

## What the JwtAuthFilter does

1. Blocks /internal/** and the book copy borrow and return endpoints (403). Only Loan Service may call them, and it does not use the gateway.
2. Removes X-User-Id, X-User-Role and X-Internal-Service-Key sent by the client.
3. Lets /api/auth/login and /api/auth/register through without a token.
4. For everything else: checks the Bearer token (HS256, same secret as Member Service) and its expiry. Without a valid token the answer is 401.
5. Sets X-User-Id (token sub) and X-User-Role (first value of roles) for the services behind it.

The Authorization header is passed on because Fines Service checks the token itself. CORS is open for development in application.yml.

## Settings

| Variable | Default |
|---|---|
| SERVER_PORT | 8080 |
| EUREKA_URL | http://localhost:8761/eureka/ |
| JWT_SECRET | development value, must match Member Service |

## Run

    docker compose up --build api-gateway

Or without Docker: `mvn spring-boot:run`. Eureka must be running.
