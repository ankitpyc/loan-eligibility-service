# Loan Eligibility Service

Spring Boot service that evaluates loan applications and returns a single offer at the requested tenure. Every decision (approved or rejected) lands in an in-memory H2 audit table.

Built against the RBI Innovation Hub take-home brief.

## Requirements

Java 21. The Gradle wrapper handles everything else.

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

Rejected payloads drop `offer`, set `riskBand: null`, and add a `rejectionReasons` array (one or more of `CREDIT_SCORE_TOO_LOW`, `AGE_TENURE_LIMIT_EXCEEDED`, `EMI_EXCEEDS_60_PERCENT`, `EMI_EXCEEDS_50_PERCENT_OF_INCOME`).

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

## Layout

- `controller/` — `POST /applications` endpoint
- `dto/` — request/response records with bean validation
- `domain/` — enums plus the in-memory `Decision` / `Offer` records
- `service/` — calculators, rule engine, orchestrator
- `repository/` — JPA entity and Spring Data repository for the audit table
- `exception/` — global handler for validation 400s

Design notes and trade-offs live in [`DEVELOPMENT_NOTES.md`](./DEVELOPMENT_NOTES.md).
