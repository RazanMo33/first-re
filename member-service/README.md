# Member Service

Registration, login and account management. It issues the JWT that the other services check.

- Port: 8081
- Eureka name: member-service
- Database: member_db
- Swagger: http://localhost:8081/swagger-ui.html

## Endpoints

Paths are the same through the gateway.

| Method and path | Who | What it does |
|---|---|---|
| POST /api/auth/register | anyone | Create a MEMBER account |
| POST /api/auth/login | anyone | Returns the JWT |
| GET /api/members/me | any logged in user | Own profile |
| GET /api/members?role= | ADMIN | List accounts |
| GET /api/members/{id} | ADMIN | One account |
| POST /api/members | ADMIN | Create a MEMBER or LIBRARIAN |
| PUT /api/members/{id} | ADMIN | Edit name, email, role, optional password |
| PATCH /api/members/{id}/disable | ADMIN | Disable an account |
| PATCH /api/members/{id}/enable | ADMIN | Enable an account |

## Business rules

- Public registration always creates a MEMBER.
- Emails are unique.
- A disabled account cannot log in.
- ADMIN accounts cannot be edited or disabled through the API.
- Passwords are 8 to 72 characters and stored with BCrypt.

## Token

HS256, valid for 60 minutes. Claims: sub (user id), roles, memberId, name, email. The secret must be the same in the gateway, this service and Fines Service.

## Settings

| Variable | Default |
|---|---|
| SERVER_PORT | 8081 |
| DB_URL | jdbc:mysql://localhost:3306/member_db |
| DB_USERNAME / DB_PASSWORD | root / root12345 |
| EUREKA_URL | http://localhost:8761/eureka/ |
| JWT_SECRET | development value in application.yml |
| JWT_EXPIRATION_MINUTES | 60 |
| SEED_ENABLED | true |

When the users table is empty the three demo accounts from the main README are created.

## Run

    docker compose up --build member-service

Or without Docker (MySQL and Eureka must already be running):

    mvn spring-boot:run

## OCL

    context User inv UniqueEmail:
      User.allInstances()->isUnique(email)
    -- AuthService.register and UserService.createUser/updateUser (existsByEmail), unique column in the database

    context RegisterRequest inv PasswordLength:
      self.password.size() >= 8 and self.password.size() <= 72
    -- @Size on RegisterRequest, CreateUserRequest and UpdateUserRequest

    context AuthService::login(r : LoginRequest)
      pre ActiveAccount: User.allInstances()->any(u | u.email = r.email).accountStatus = AccountStatus::ACTIVE
    -- AuthService.login checks isActive()

    context User::disable()
      pre  NotAdmin: self.role <> Role::ADMIN and self.accountStatus = AccountStatus::ACTIVE
      post Disabled: self.accountStatus = AccountStatus::DISABLED
    -- User.disable()

## AOP

- ExecutionTimeAspect (@Around): logs how long each service method takes. Pointcut: every method in the service package.
- ServiceAuditAspect (@AfterReturning): logs successful register, login, create, update, enable and disable. It logs only the method name because arguments contain passwords.
- ServiceAuditAspect (@AfterThrowing): logs any service method that fails.
