# Loan Eligibility Service

Spring Boot service that evaluates loan applications and returns a single offer at the requested tenure. Every decision (approved or rejected) lands in an in-memory H2 audit table.

## Requirements

Java 21.

## Run

```bash
./gradlew bootRun
```

Service listens on `http://localhost:8080`. State lives in H2 in-memory and resets on restart.

## Tests

```bash
./gradlew test
```

34 tests: unit coverage for the EMI calculator, risk band classifier, interest rate calculator, eligibility rule engine, and offer generator, plus a `@SpringBootTest` MockMvc suite for `POST /applications`.

## Example request

```bash
curl -X POST http://localhost:8080/applications \
  -H 'content-type: application/json' \
  -d '{
    "applicant": {"name":"Asha","age":30,"monthlyIncome":150000,"employmentType":"SALARIED","creditScore":780},
    "loan": {"amount":500000,"tenureMonths":36,"purpose":"PERSONAL"}
  }'
```

Approved:

```json
{
  "applicationId": "5a0496bc-ccff-4b7a-b95b-f923d2bdb354",
  "status": "APPROVED",
  "riskBand": "LOW",
  "offer": {
    "interestRate": 12,
    "tenureMonths": 36,
    "emi": 16607.15,
    "totalPayable": 597857.40
  }
}
```

Rejected (e.g. drop the credit score below 600):

```json
{
  "applicationId": "...",
  "status": "REJECTED",
  "riskBand": null,
  "rejectionReasons": ["CREDIT_SCORE_TOO_LOW"]
}
```

Possible reasons: `CREDIT_SCORE_TOO_LOW`, `AGE_TENURE_LIMIT_EXCEEDED`, `EMI_EXCEEDS_60_PERCENT`, `EMI_EXCEEDS_50_PERCENT_OF_INCOME`.

## Validation errors

Invalid input returns HTTP 400 with field-path errors:

```json
{
  "message": "Validation failed",
  "fieldErrors": {
    "applicant.age": "age must be at least 21",
    "loan.amount": "amount must be at least 10,000"
  }
}
```

## Business rules

- **Risk band** from credit score: 750+ LOW, 650–749 MEDIUM, 600–649 HIGH. Below 600 is rejected outright.
- **Final interest rate** = 12% base + risk premium (0 / 1.5 / 3%) + employment premium (+1% for SELF_EMPLOYED) + loan-size premium (+0.5% above 10L).
- **EMI** is computed via the standard amortisation formula on `BigDecimal`, scale=2, HALF_UP.
- **Rejected** if any of: credit score < 600, age + tenure > 65, EMI > 60% of monthly income, or EMI > 50% at the requested tenure.

Numbers and formulas live as `private static final` constants in `service/` (see `DEVELOPMENT_NOTES.md` for the plan to externalise them).

## Database

H2 in-memory by default. To inspect the audit table while the service is running:

- Open `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:loanaudit`
- User: `sa` (blank password)
- Run `SELECT * FROM LOAN_APPLICATION_RECORD;`

To swap to Postgres or MySQL: replace the driver in `build.gradle` and update the datasource block in `src/main/resources/application.properties`. The JPA layer doesn't change.

## Layout

- `controller/` — `POST /applications` endpoint
- `dto/` — request/response records with bean validation
- `domain/` — enums plus the in-memory `Decision` / `Offer` records
- `service/` — calculators, rule engine, orchestrator
- `repository/` — JPA entity and Spring Data repository for the audit table
- `exception/` — global handler for validation 400s

Design notes and trade-offs live in [`DEVELOPMENT_NOTES.md`](./DEVELOPMENT_NOTES.md).
