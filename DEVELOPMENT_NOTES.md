# Development Notes

## Approach

Spec sections → packages: `dto/`, `domain/`, `service/`, `repository/`, `exception/`, `controller/`. Each calculator is its own `@Component`, so the orchestrator (`LoanApplicationService`) is a thin sequence of injected calls.

Build order was bottom-up. DTOs and domain records first so things compile. Then the EMI calculator, since it's the financial core. Then the simpler classifier, rate calculator, and rule engine. Orchestrator and controller stitched on top. Persistence and the global exception handler last.

## Design decisions

The service layer reads DTOs directly. I considered separate domain value objects (`Applicant`, `LoanRequest`), but their shapes would be identical to the wire shapes, so the mapper would be pure ceremony. If a domain `Applicant` ever needs derived fields, that would be the time to introduce the split.

`Decision` is a record with `approved()` and `rejected()` factory methods. The factories prevent constructing inconsistent decisions such as APPROVED with rejection reasons populated.

**Months instead of years for the age+tenure check.** The spec says "age + tenure (in years) > 65", but tenure is supplied in months. Integer division (`tenureMonths / 12`) drops fractional years, and `Math.ceil` is arbitrary. The exact comparison converts everything to months: `age * 12 + tenureMonths > 65 * 12`.

**EMI uses `MathContext.DECIMAL64` internally.** `BigDecimal.pow(int)` is exact but unbounded; `(1.01)^36` expands to dozens of decimal digits. DECIMAL64 caps it at 16 significant digits, which is more than sufficient. The final result is rounded to scale 2 HALF_UP per the spec.

The first pass had `@JsonInclude(NON_NULL)` at the class level, which silently dropped `riskBand: null` from rejected responses. This was caught on re-reading the spec example. Moving the annotation to the `offer` and `rejectionReasons` fields only ensures `riskBand` serializes as explicit null on rejection, matching the spec example.

Rejection reasons are stored in the audit table as a comma-joined string via an `AttributeConverter`. An `@ElementCollection` join table was excessive for at most four short enum names per row.

**H2 in-memory** so the reviewer can clone and run without Docker or a local Postgres. The trade-off is that audit state vanishes on restart, and `ddl-auto=update` is performing the role of Flyway. Both are addressed under "what I'd add next".

Spring Boot 3.4.1 was chosen over 4.0.x. I have prior experience with the 3.4 line and it has proven stable in production use. Boot 4.x is the latest GA but is still relatively new, and the project benefits more from a known-stable foundation than from being on the leading edge.

## Trade-offs

Interest rate uses the scale that arises from the arithmetic, not a forced scale=2. The spec mandates "BigDecimal, scale=2" in the EMI section, but the example response shows `13.5` at scale 1. I prioritised matching the example, so the rate serializes as `12`, `12.5`, `13.5`, or `16.5`. The downside is mild JSON inconsistency between `12` and `13.5`.

**Two EMI caps, two distinct rejection codes.** Section 3 of the spec defines the 60% cap as an eligibility rule; section 6 defines the 50% cap as an offer-validity rule. I encoded them as separate reasons (`EMI_EXCEEDS_60_PERCENT` and `EMI_EXCEEDS_50_PERCENT_OF_INCOME`). They cannot fire together: eligibility runs first, and if it passes, the 50% gate is the only remaining rejection path. This keeps the audit trail unambiguous about which rule caught a given application.

Unit tests were added in one commit rather than per-component (TDD-style). I built the calculation layer end-to-end, then wrote the tests once the shapes stabilised. This is listed under improvements because the commit log reads slightly retrospective as a result.

Lending policy is hardcoded. Every business number — base rate, premiums, score band floors, EMI caps, large-loan threshold — lives as a `private static final` constant on a calculator class. In a real product these belong in configuration. Externalising them properly is a non-trivial change and is covered separately under "what I'd add next".

## Assumptions

- Sub-600 credit scores still classify as `HIGH` rather than triggering a separate error. The classifier slots them at the bottom band, and they never reach the offer path because `EligibilityRuleEngine` rejects them first. The implicit contract is that `classify()` is only meaningful for scores ≥ 600. If that ever changes, the method should throw on lower inputs.
- Zero annual rate is guarded in `EmiCalculator` (returns `principal / tenure`). Not exercised by the current spec (minimum rate is 12%), but it prevents division-by-zero if `BASE_RATE` is ever set to 0.
- Decision is synchronous and persisted in the same transaction as the response. No background processing, no eventual consistency.
- The same `applicationId` is generated once per request and used for both the response and the audit row. No idempotency check on duplicate submissions.
- The applicant name is bounded at 100 characters via `@Size(max=100)`. Free-text fields without a length cap are an anti-pattern in storage layers.

## What I'd add with more time

- **Endpoint security.** `POST /applications` is currently unauthenticated, and the H2 console runs with default credentials. A production deployment would sit behind gateway auth (OAuth2/JWT for B2B integrators, session auth for the customer-facing app), use `@PreAuthorize` on the controller, disable the H2 console outside the dev profile, rate-limit at the gateway, and tie request logs to caller identity for compliance audits.
- **Flyway migrations and a Postgres profile.** `ddl-auto=update` is a development shortcut; production should never let Hibernate alter the schema. A `V1__create_loan_application_record.sql` script combined with `spring.jpa.hibernate.ddl-auto=validate` and an `application-postgres.yml` profile is the production path. H2 stays as the default for review convenience.
- **Externalise the lending policy.** `BASE_RATE`, risk premiums, score band floors, EMI caps, and the large-loan threshold are currently baked into constants. In a real lending product these change without redeploys (repo rate moves, promotional campaigns, risk policy reviews). A `LendingPolicy` record bound to `application.yml` under `lending.policy.*`, injected into the four calculators that need it, with profile overrides for staging and prod.
- Idempotency. A lending submission should accept an `Idempotency-Key` header and dedupe retries. Currently every retry creates a new `applicationId` and a new audit row.
- Audit query endpoint. The service writes to the audit table but never reads from it. A `GET /applications/{id}` returning the persisted decision would close the loop.
- OpenAPI docs via `springdoc-openapi-starter-webmvc-ui`. Two-line dependency, provides a live Swagger UI at `/swagger-ui.html`.
- Domain value objects for `Applicant` and `LoanRequest`. Justified once the service grows business rules that don't translate cleanly from the wire shape — normalised name, derived credit-score buckets, etc.
- Per-component test commits instead of one batch. Cleaner git history and closer to what a TDD pass would look like.
