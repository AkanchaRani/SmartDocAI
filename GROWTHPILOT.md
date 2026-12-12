# GrowthPilot AI · Phase 2

## Business goal

The example entrepreneur runs a neighbourhood kirana in Patna. A receipt tells the owner what sold. On its own it does not tell them which previous buyers returned, who has stopped visiting or whether the shop can answer a customer's recent product question.

For June 1–30, 2026, the example goal is a repeat-purchase rate of at least **60%**, above the preceding period's rate. Count each customer who bought in the 30 days immediately before the period once. The numerator is the number of those customers who make at least one purchase during the period. New buyers enter a future cohort. Multiple receipts from a returning buyer count once. Dates are inclusive and calculations use the store's recorded data date.

| Synthetic fixture | Eligible previous buyers | Returned | Rate |
|---|---:|---:|---:|
| Baseline, May 2–31 | 5 | 2 | 40% |
| Measurement, June 1–30 | 8 | 4 | 50% |

The sample improved by 10 percentage points and finished 10 points below target. It contains 12 customer aliases, 6 catalogue items, 18 receipts and 7 inactive customers at June 30. All figures are reproducible from stored examples. They provide no evidence of income growth, outreach effectiveness or cause and effect.

**Definition of done for the goal.** The measurement window has closed, both cohorts have customers, the exact repeat rate meets the target and exceeds the baseline. The UI displays the counts, dates, percentage and status. A missing denominator produces an unavailable rate. A partial period remains in progress. Configure the target, dates or inactivity threshold to test alternative hypotheses.

**Assumptions for a real pilot.** Verify receipt coverage, stable customer identities, consent, channel preferences, purchase cycles and stock freshness with the merchant. Seasonal demand, discounts and missing cash receipts could change both cohorts. A future evaluation would need consented observations and a credible comparison group to estimate incremental impact.

## Using the workspace

Sign in, choose Autonomous AI Worker, then select **Load sample store**. The sample loads on request in a single transaction. Reopening it preserves edits. Add store creates an empty separate business. Store details controls the date through which records have been collected.

Use **Customers** to change a preference or review the customer's transactions, enquiries and interaction notes. Use **Catalogue** to update observed stock and prices. **Transactions** accepts one or more receipt lines with the price paid at sale. Enter an opening or historical receipt without deducting stock a second time. Catalogue quantities are observations and need separate updates. **Opportunities** lists inactive customers, including cases that need a data correction. **Goal** changes the measurement configuration. The Hindi toggle changes interface labels. Store-entered text retains its original language.

## Context and ownership

An authenticated session supplies the owner ID. Services check ownership of the business, then check each referenced customer, product and enquiry within it. The existing SmartDocAI session and CSRF protection cover all write routes.

Inactivity starts when the latest purchase reaches the configured number of days (default 30). A customer without purchase history stays in a separate category. Retrieval prioritizes recent open product enquiries, then recent purchase lines. Ties use record IDs for deterministic ordering. Up to ten recent receipts, open enquiries and interactions are linked to each summary. A catalogue price and positive stock observation at most seven days old are required for an item match. Stale questions, contradictory preferences, opt-outs and missing records carry explicit reasons. Reviewers can correct the source records and refresh.

Policies belong to one business. Add plain text or explicitly copy the latest generated document from one of the owner's SmartDocAI projects. A copy keeps its source document ID and date. Other technical documents are never automatically included. Customer, receipt, enquiry, policy and interaction IDs are the references available to a future worker for memory and provenance. A Phase 3 execution log would need to reference these IDs and record decisions, approvals, retries and outcomes. Phase 2 performs no autonomous execution.

## API

All paths below are relative to `/api/growthworker/businesses`. Responses use the shared `ApiResponse` envelope.

| Resource | Operations |
|---|---|
| Collection and sample | GET or POST the collection, POST `/sample` |
| Business profile | GET or PUT `/{id}` |
| Catalogue and customers | GET or POST `/{id}/products` and `/{id}/customers`, PUT a specific record |
| Purchases and notes | GET or POST `/{id}/transactions`, `/{id}/enquiries` and `/{id}/interactions` |
| Resolve an enquiry | PUT `/{id}/enquiries/{enquiryId}/resolve` |
| Business knowledge | GET or POST `/{id}/policies` |
| Goal | GET or PUT `/{id}/goal` |
| Review | GET `/{id}/overview`, `/{id}/opportunities`, `/{id}/customers/{customerId}/context` or `/{id}/snapshot` |

## Engineering and evaluation notes

- The recovered checkout contained 13 worker Java files. Compiling them and running the five existing tests provided a baseline before extending the data service. The new module stays in the growthworker Java package and static directory.
- The sample loader locks the owner during initialization. A unique sample-owner key makes reloads idempotent across store renames. Receipt codes are unique within a business. The server stores receipt prices separately from the current catalogue price.
- The dashboard loads a business snapshot for small-store use. It keeps the last successful response in page memory on connection failure and offers refresh. Writes require connectivity. No customer records are persisted in browser storage. Larger stores would need paging, aggregates and more selective context queries.
- Six GrowthPilot integration tests exercise seeded metrics, date boundaries, missing information, stock freshness, consent, receipt prices, business and account isolation, enquiry resolution and explicit policy copies. Five shared security tests cover the public icon, authentication, workspace switching and the existing SmartDocAI document and PDF flows. One additional test starts the application context.
- The first isolated MySQL server started. Its shared-memory client connected, but the JDBC named pipe returned access denied. This prompted a separate loopback verification. The first Maven package run could not download the JAR plugin's dependencies from Maven Central. Neither experiment required a runtime dependency change.
- All 12 tests passed on H2 and on an isolated MySQL 8.0.46 instance. A schema query confirmed that growth_policy.content uses TEXT. A generated SmartDocAI document was copied into an owned store policy and its full text was checked.
- Headless Edge exercised registration, both workspaces, catalogue and customer edits, receipts, enquiries, interactions, stock exclusions, goal changes, policy creation and import, PDF output and logout against the executable JAR. The first walkthrough found failed favicon requests. The repeated walkthrough recorded zero browser console errors or HTTP error responses. All seven GrowthPilot views fit at 390, 768 and 1280 CSS pixels in English and Hindi.
- Standard Maven packaging remains open. The test phase passed, but Maven Central was inaccessible and the local cache lacked dependencies for maven-jar-plugin 3.4.2. The executable used for the walkthrough was assembled from the compiled classes and runtime dependencies with Spring Boot Repackager 3.5.16.
