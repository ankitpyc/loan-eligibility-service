# Development Notes

## Approach

Mapped the spec sections to a layered package structure: `dto/` for the API contract, `domain/` for enums and in-memory records, `service/` for calculators and orchestration, `repository/` for persistence, `exception/` for the global error handler, `controller/` for the HTTP entry point. Each calculator is its own `@Component` so the orchestrator (`LoanApplicationService`) becomes a thin sequence of injected calls.

Built bottom-up: DTOs and domain records first so shapes compile-check, then the EMI calculator (the financial core), then the simpler classifier / rate calculator / rule engine pieces, then the orchestrator and controller. Persistence and the global exception handler came last.

## Design decisions

**Layered with one deliberate shortcut.** The service layer reads `ApplicantDto` / `LoanDto` directly instead of mapping to separate domain value objects (`Applicant`, `LoanRequest`). Their shapes would be identical, so the mapper would be pure ceremony. If they ever diverge (e.g., a domain `Applicant` carries derived fields), that's the time to split. For a service this small, the split would add files without a real win.

**`Decision` as a domain record with `approved()` / `rejected()` factories.** Keeps the two terminal states unambiguous and prevents constructing an inconsistent decision (e.g., APPROVED with `rejectionReasons` populated).

**Age + tenure compared in months, not years.** Spec says "age + tenure (in years) > 65" but tenure is supplied in months. Converting via integer division (`tenureMonths / 12`) loses 11/12 of the year for non-multiples; using `Math.ceil` is arbitrary. Comparing `age * 12 + tenureMonths > 65 * 12` is exact and treats partial years correctly.

**`MathContext.DECIMAL64` for the EMI intermediate.** `BigDecimal.pow(int)` is exact but produces unbounded precision for non-trivial bases — `(1.01)^36` expands to dozens of digits. DECIMAL64 (16 significant digits) is plenty for our scale and lets `pow(n, MathContext)` terminate. Final result is rounded to scale 2 HALF_UP per spec.

**`@JsonInclude(NON_NULL)` at field level on `LoanDecisionResponse`.** Started with class-level which dropped `riskBand: null` from rejected payloads. Caught it on re-reading the spec. Moving to field-level on `offer` and `rejectionReasons` keeps `riskBand` serialized as explicit null on rejection, matching the spec example.

**Rejection reasons stored as a comma-joined string in the audit table.** `AttributeConverter` over `List<RejectionReason>`. Avoids an `@ElementCollection` join table for what's at most four short enum names per row.

**H2 in-memory.** Reviewer runs `./gradlew bootRun` and everything works without Docker or a local Postgres. The trade-off is that audit state vanishes on restart and `ddl-auto=update` is doing what Flyway should be doing in production. Both flagged in "what I'd add next."

**Spring Boot 3.4.1, not 4.0.x.** I've worked with 3.4.x before and it's been rock-solid. Boot 4 is the latest GA but still new in the wild — I'd rather build on a version I know than debug a fresh major release.

## Trade-offs

**Interest rate scale is natural, not forced.** Spec says "BigDecimal, scale=2" in the EMI section, but the example response shows `13.5` (scale 1). I left the rate at whatever scale arises from `BASE_RATE + premium` arithmetic, so it serializes as `12`, `12.5`, `13.5`, `16.5`. Forcing scale=2 would emit `12.00` which doesn't match the example. The downside is `interestRate: 12` vs `13.5` looks slightly inconsistent in JSON.

**Two EMI caps as distinct rejection reasons.** Spec section 3 has the 60% eligibility cap; section 6 has the 50% offer affordability cap. I treated them as distinct rules with distinct `RejectionReason` codes (`EMI_EXCEEDS_60_PERCENT` vs `EMI_EXCEEDS_50_PERCENT_OF_INCOME`). They never fire on the same application: eligibility runs first; if it passes, the offer affordability gate is the only thing left that can reject. Makes it clear from the audit row which rule rejected the application.

**Unit tests added in one commit instead of TDD-per-component.** A purer history would have a test commit immediately after each calculator. I built the calculation layer end-to-end, then added the test suite once the shapes stabilized. Listed in "improvements" because the commit log reads slightly retrospective.

**Hardcoded lending policy.** All business numbers (base rate, premiums, score boundaries, EMI caps, loan size threshold) live in `private static final` constants on the calculators. In a real product they belong in config. Called out in detail in "what I'd add next" because externalizing them properly is a non-trivial change on its own.

## Assumptions

- Sub-600 credit scores get classified as `HIGH` by `RiskBandClassifier` for code simplicity. They never reach the offer path in practice because `EligibilityRuleEngine` rejects them first. Documenting the contract: `classify` is only meaningful for scores ≥ 600. If that ever changes, throw on lower inputs.
- Zero annual rate is guarded in `EmiCalculator` (returns `principal / tenure`). Not exercised by the current spec (minimum rate is 12%) but the guard prevents division-by-zero if the base rate is ever configured to 0.
- Decision is synchronous and persisted in the same transaction as the response. No background processing, no eventual consistency.
- The same `applicationId` is generated once per request and used for both the response and the audit row. No idempotency check on duplicate submissions.
- Name is bounded at 100 characters. Free-text without a length cap is an anti-pattern in storage layers.

## What I'd add with more time

- **Endpoint security.** Right now `POST /applications` is wide open and the H2 console runs with default credentials. A real lending service would sit behind gateway auth (OAuth2 / JWT for B2B integrators, session auth for the customer-facing webapp), use `@PreAuthorize` on the controller, disable the H2 console outside the dev profile, rate-limit at the gateway, and tie request logs to caller identity for compliance trace.
- **Flyway migrations + Postgres profile.** `ddl-auto=update` is a dev shortcut. Production should never let Hibernate alter schema. A `V1__create_loan_application_record.sql` script plus `spring.jpa.hibernate.ddl-auto=validate` plus an `application-postgres.yml` profile is the production path. H2 stays as the default for review convenience.
- **Externalize lending policy via `@ConfigurationProperties`.** Right now `BASE_RATE`, risk premiums, score band floors, EMI caps, and the large-loan threshold are all baked into constants. In a real lending product these change without redeploys — RBI repo rate moves, promo offers, risk policy reviews. A `LendingPolicy` record bound to `application.yml` under `lending.policy.*`, injected into the four calculator beans, would let ops tune them via config with profile-based overrides for staging/prod.
- **Idempotency.** A lending submission should accept an `Idempotency-Key` header and dedupe retries. Currently every retry creates a fresh `applicationId` and a fresh audit row.
- **Audit query endpoint.** We write to the audit table but never read from it. A `GET /applications/{id}` returning the persisted decision would close the loop.
- **OpenAPI docs** via `springdoc-openapi-starter-webmvc-ui`. Two-line dependency, gives a live Swagger UI at `/swagger-ui.html`.
- **Domain value objects for `Applicant` / `LoanRequest`.** Justified once the service grows business rules that don't translate cleanly from the wire shape (normalised name, derived credit score buckets, etc.).
- **Per-component test commits instead of one batch.** Cleaner git history; closer to what a TDD pass would have looked like.
