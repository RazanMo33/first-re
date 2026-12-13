# Fines Service

Fines for books returned late, cash payments, and the daily fine rate.

- Port: 8084
- Eureka name: fines-service
- Database: fines_db
- Swagger: http://localhost:8084/swagger-ui.html (use Authorize and paste a JWT)

This service checks the JWT itself with Spring Security. The token needs a `roles` claim (MEMBER, LIBRARIAN or ADMIN) and the user id as `sub`. Members also need a numeric `memberId` claim.

## Endpoints

| Method and path | Who | What it does |
|---|---|---|
| GET /api/fines | ADMIN, LIBRARIAN | All fines |
| GET /api/fines/unpaid | ADMIN, LIBRARIAN | Unpaid fines |
| GET /api/fines/{id} | ADMIN, LIBRARIAN | One fine |
| GET /api/fines/member/{memberId} | ADMIN, LIBRARIAN, or that MEMBER | Fines of a member |
| POST /api/fines/{id}/payments | LIBRARIAN | Record the cash payment `{"amount": 15.00}` |
| GET /api/fines/payments | ADMIN, LIBRARIAN | Payment history |
| GET /api/fines/settings/daily-rate | any logged in user | Current rate |
| PUT /api/fines/settings/daily-rate | ADMIN | Change the rate `{"dailyRate": 7.50}` |

Internal: POST /internal/fines/loans/{loanId}/calculate with the X-Internal-Service-Key header. Loan Service calls it after a late return. The gateway blocks /internal.

## Business rules

- A fine is created only after the loan is RETURNED and was late. On time returns get no fine.
- One fine per loan. Calling calculate again returns the existing fine.
- Total = daily rate x overdue days. The rate used is saved on the fine.
- A new daily rate affects only fines created after the change.
- A payment must equal the full fine. No partial payments, cash only.
- A fine that is already PAID cannot be paid again.
- The payment and the PAID status are saved in one transaction.

The service reads the loan from Loan Service (Feign, GET /internal/loans/{id}) to get the dates and overdue days.

## Settings

| Variable | Default |
|---|---|
| SERVER_PORT | 8084 |
| DB_URL | jdbc:mysql://localhost:3306/fines_db |
| DB_USERNAME / DB_PASSWORD | root / root12345 |
| EUREKA_URL | http://localhost:8761/eureka/ |
| JWT_SECRET | development value, must match Member Service and the gateway |
| INTERNAL_SERVICE_API_KEY | dev-internal-key-change-me, must match Loan Service |
| FINE_DAILY_RATE | 5.00 (used until an admin sets a rate) |

## Run

    docker compose up --build fines-service

Or without Docker:

    mvn spring-boot:run

Test: `mvn test`.

## OCL

    context Fine inv TotalAmount:
      self.totalAmount = self.dailyRate * self.overdueDays
    -- Fine constructor

    context Fine inv OneFinePerLoan:
      Fine.allInstances()->isUnique(loanId)
    -- FineService.generateForReturnedLoan (findByLoanId), unique constraint uk_fine_loan

    context FineService::generateForReturnedLoan(loanId : Long)
      pre: loan.status = 'RETURNED' and loan.overdueDays > 0
    -- checks in FineService.generateForReturnedLoan

    context FineService::recordPayment(f : Fine, amount : Real)
      pre : f.status = FineStatus::UNPAID and amount = f.totalAmount
      post: f.status = FineStatus::PAID
    -- Fine.assertUnpaid(), Fine.markPaid(), amount check in FineService.recordPayment

    context Fine inv PaidHasPayment:
      self.status = FineStatus::PAID implies FinePayment.allInstances()->exists(p | p.fine = self)
    -- one transaction in recordPayment, unique fine_id on fine_payments

    context LibrarySettings inv PositiveRate:
      self.dailyFineRate > 0
    -- @DecimalMin on DailyRateRequest and the check in FineService.updateDailyRate

## AOP

- ExecutionTimeAspect (@Around): time of every service method.
- ServiceCallLoggingAspect (@Before and @AfterReturning): logs when a service method starts and when it finishes.
