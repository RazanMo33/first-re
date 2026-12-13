# Loan Service

Borrow requests, loans, renewals and returns.

- Port: 8083
- Eureka name: loan-service
- Database: loan_db
- Swagger: http://localhost:8083/swagger-ui.html

The user comes from the X-User-Id and X-User-Role headers set by the gateway.

## Endpoints

All paths start with /api/loans.

| Method and path | Who | What it does |
|---|---|---|
| POST /borrow-requests | MEMBER | Ask to borrow a copy `{"bookCopyId": 1}` |
| POST /borrow-requests/{id}/cancel | MEMBER | Cancel while pending |
| GET /borrow-requests/my | MEMBER | My requests |
| GET /borrow-requests/pending | LIBRARIAN | Pending requests |
| POST /borrow-requests/{id}/approve | LIBRARIAN | Creates the loan, copy becomes BORROWED |
| POST /borrow-requests/{id}/reject | LIBRARIAN | Reject |
| GET /my?status= | MEMBER | My loans |
| GET /active | LIBRARIAN | Active loans |
| POST /{loanId}/return-request | MEMBER | Loan becomes RETURN_REQUESTED |
| GET /return-requests | LIBRARIAN | Loans waiting for confirmation |
| POST /{loanId}/confirm-return | LIBRARIAN | Loan becomes RETURNED, copy AVAILABLE |
| POST /{loanId}/renewal-requests | MEMBER | Ask to renew |
| GET /renewal-requests/my | MEMBER | My renewal requests |
| GET /renewal-requests/pending | LIBRARIAN | Pending renewals |
| POST /renewal-requests/{id}/approve | LIBRARIAN | Due date moves forward |
| POST /renewal-requests/{id}/reject | LIBRARIAN | Due date stays |

Internal endpoints for Fines Service (not reachable through the gateway, need the X-Internal-Service-Key header): GET /internal/loans/{id} and GET /internal/loans/overdue.

## Business rules

- A member can only request a copy that is available.
- A request can be approved, rejected or cancelled only while it is pending.
- Approving a request takes the copy in Book Service first. If another request already took it the answer is 409.
- Default loan is 14 days. A renewal adds 7 days, and only after a librarian approves it.
- Only an active loan can be renewed or have a return requested.
- A loan becomes RETURNED only when a librarian confirms the physical return.
- If the return is late, Fines Service is told after the transaction commits. If Fines Service is down the return stays confirmed and an error is logged. Call POST /internal/fines/loans/{id}/calculate later.

## Calls to other services

- Book Service through Eureka (Feign): get copy, borrow, return.
- Fines Service through Eureka (Feign): calculate fine after a late return.

## Settings

| Variable | Default |
|---|---|
| DB_URL | jdbc:mysql://localhost:3306/loan_db |
| DB_USERNAME / DB_PASSWORD | root / root12345 |
| EUREKA_URL | http://localhost:8761/eureka/ |
| INTERNAL_SERVICE_API_KEY | dev-internal-key-change-me (same value as Fines Service) |
| library.loan.default-duration-days | 14 |
| library.loan.renewal-duration-days | 7 |

The port is fixed at 8083 in application.yml.

## Run

    docker compose up --build loan-service

Or without Docker:

    mvn spring-boot:run

Tests: `mvn test`. db/schema.sql has the table definitions.

## OCL

    context BorrowRequest inv PendingOnlyDecision:
      self.decisionBy->notEmpty() implies self.status <> BorrowRequestStatus::PENDING

    context BorrowRequestService::approve(r : BorrowRequest)
      pre : r.status = BorrowRequestStatus::PENDING and r.bookCopy.status = CopyStatus::AVAILABLE
      post: Loan.allInstances()->exists(l | l.borrowRequest = r and l.status = LoanStatus::ACTIVE)
            and r.bookCopy.status = CopyStatus::BORROWED
    -- BorrowRequest.assertPending(), BookServiceAdapter.borrowCopy (409 if taken)

    context BorrowRequestService::cancel(r : BorrowRequest)
      pre : r.status = BorrowRequestStatus::PENDING
    -- BorrowRequest.cancel()

    context RenewalService::submit(l : Loan)
      pre : l.status = LoanStatus::ACTIVE
    -- Loan.assertActive()

    context RenewalService::approve(rr : RenewalRequest)
      pre : rr.status = RenewalStatus::PENDING and rr.loan.status = LoanStatus::ACTIVE
      post: rr.loan.dueDate = rr.loan.dueDate@pre + renewalDays
    -- RenewalService.approve, Loan.renew

    context RenewalService::reject(rr : RenewalRequest)
      post: rr.loan.dueDate = rr.loan.dueDate@pre

    context Loan inv ReturnedHasDate:
      self.status = LoanStatus::RETURNED implies self.returnDate->notEmpty()
    -- Loan.confirmReturn sets both together

    context LoanService::confirmReturn(l : Loan)
      pre : l.status <> LoanStatus::RETURNED
      post: l.status = LoanStatus::RETURNED and l.bookCopy.status = CopyStatus::AVAILABLE
    -- Loan.assertReturnable(), BookServiceAdapter.releaseCopy
