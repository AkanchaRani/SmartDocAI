# GrowthPilot AI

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

Policies belong to one business. Add plain text or explicitly copy the latest generated document from one of the owner's SmartDocAI projects. A copy keeps its source document ID and date. Other technical documents are never automatically included. Customer, receipt, enquiry, policy and interaction IDs are the references available to a future worker for memory and provenance. The Phase 3 worker records its decisions, approvals, retries and outcomes against these references.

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

## Phase 3 worker

Open **Worker** in the grocery workspace. Starting a run gives the scheduler permission to analyze that store. The merchant can close the browser. Each run can prepare one intervention and record one simulated interaction. A later receipt supplies a measurable outcome. The worker does not generate purchases, infer revenue or attribute a return to the intervention.

### Inference modes

| GROWTH_MODEL_BACKEND | Planner | Required service |
|---|---|---|
| reference (default) | Deterministic comparison. Select the highest-ranked eligible option and its first supported source. | None |
| ollama | Schema-constrained POST to /api/chat | A locally served model |
| llamacpp | JSON-schema chat completion at /v1/chat/completions | A locally served compatible model |

Set GROWTH_MODEL_NAME to the installed model name and GROWTH_MODEL_PORT to its local listening port. Both adapters use loopback HTTP. GROWTH_MODEL_TIMEOUT_MS defaults to 25000 and accepts 50–90000. No model download, remote API key or paid call is part of startup. The planner identity is saved with each run. A configured model failure ends or retries that same run. Switching modes requires an explicit configuration change. Live inference quality, latency and comparison against the reference planner remain unmeasured.

### Handoffs and permissions

| Actor | Input and permitted work | Durable result |
|---|---|---|
| Context and opportunity analysis | Read the owned store, goal window, prior-buyer cohort, consent, receipts, recent enquiries, notes, catalogue and policies. Remove already-returned buyers and customers handled in this goal window. | Timestamped evidence for up to five customer/product choices, or a stopping reason |
| Planner | Choose a supplied option and an enquiry or purchase basis, or stop. The model receives record data as untrusted text. It has no SQL or messaging interface. | Validated choice and provider identity |
| Policy and approval checks | Check the selected source and generate the draft using its recorded product and price. Store policy titled BLOCK_FOLLOWUP vetoes outreach. Other policy text and notes need owner review. Policies exceeding the review budget stop planning. | Draft, evidence, pause state and explicit owner decision |
| Authorized execution | Re-read the store under its write lock. Changes to the goal, measurement, policy set or selected evidence invalidate approval. | One synthetic interaction, a scoped action key and audit events committed together |
| Outcome evaluation | Recalculate the original goal from receipts. Check the selected customer for a purchase on a later recorded date. | Counts, evaluation date, later receipt ID when present, and next step |

The Java scheduler uses the existing Spring and MySQL stack. An external orchestration service would add another source of run state. New tables growth_worker_run and growth_worker_event keep state and chronological tool activity. The main path is PENDING → ANALYZING → PLANNING → AWAITING_APPROVAL → EXECUTING → COMPLETED. A run can also end FAILED or REJECTED. Pause is a persisted flag. Approval and rejection use the owner's authenticated session and CSRF token. Model calls happen outside database transactions.

A start request carries a UUID so retrying the same request returns the same run. A store has one active run at a time. The scheduler claims planning with a 105-second lease and a maximum of three attempts, including interrupted attempts. Transient provider errors wait five and ten seconds before retries. Invalid plans stop immediately. A database uniqueness constraint prevents a second action for the same store, customer and goal window. Rejection suppresses another proposal for that customer in that period. Starting a new run rechecks outcomes for the most recent 20 runs. The merchant can also reassess an individual completed follow-up.

The run API is under /api/growthworker/businesses/{business}/runs. POST starts a run with requestKey. GET lists history and GET /{id} returns the plan and timeline. POST /{id}/pause, /resume, /approve, /reject and /reassess apply the corresponding commands. Approval requires policiesReviewed=true. Raw business text remains subject to human policy interpretation. Same-day receipts cannot establish event order because the receipts store dates only.


### Phase 3 experiments

- The suite passed all 21 tests with the H2 configuration and all 21 with the isolated MySQL 8.0.46 configuration. The protocol tests use a controlled HTTP server. The restart test closes and recreates Spring against the same temporary file-backed H2 database in both configurations. The recovered approval produced exactly one interaction.
- Against the running MySQL application, a real scheduler using the reference planner reached approval, executed once and waited for later receipts. Replaying the start and approval did not duplicate the interaction. The original goal stayed at 4 returning buyers out of 8. A second run scenario invalidated a plan when its product went out of stock. A third rejected the plan. Both ended with zero new interactions.
- Workflow tests also changed price, consent and policy after approval. All blocked execution. A later synthetic receipt updated the customer's observed outcome while leaving the closed period's rate unchanged. HTTP fixtures exercised structured output, malformed decisions, timeouts and rate limits.
- A separate application boot selected the actual Ollama adapter and contacted loopback port 11434. The server was unavailable. The worker persisted three attempts and ended FAILED with PROVIDER_UNAVAILABLE and no interaction. No live LLM output was obtained. The successful end-to-end run used the deterministic reference mode.
- The standard Maven package retry still failed while resolving maven-jar-plugin dependencies from Maven Central, including file-management 3.1.0 and maven-archiver 3.6.2. The runtime demonstration used Maven-compiled classes and the application runtime dependencies. Phase 2's older executable remains a Phase 2 artifact.
- Headless Edge timed out during direct application navigation. A separate renderer check loaded the application HTML, CSS and JavaScript into Edge and forwarded its API calls to the running MySQL application through a local test bridge. The worker panel passed start, pause, resume, evidence review, approval, simulated execution and reassessment. Both languages fit at 390, 768 and 1280 CSS pixels. The renderer reported zero console errors or HTTP error responses in that check. Direct Phase 3 browser navigation remains unverified.


### Local LLM evaluation (December 2026)

The Windows CPU is an Intel Core i3-1115G4 (4 logical processors) with 7.65 GiB physical RAM. Available memory was 0.80 GiB initially and later 0.17 GiB; D: had about 68 GiB free. GPU capacity could not be verified. Neither Ollama nor llama.cpp was installed or responding on the usual loopback ports. Python did not have torch, transformers, llama_cpp or onnxruntime.

The official Qwen2.5-0.5B-Instruct GGUF Q4_K_M weights are 491 MB under Apache 2.0. They are a first CPU-only experiment. Budget roughly 1–2 GiB free RAM for a single modest-context inference server, plus the OS and application, with at least 2 GiB disk space for the model and portable runtime. These are estimates; inference speed and actual peak memory have not been measured. The Apache-licensed 1.5B Instruct Q4_K_M variant is 1.12 GB and would need more memory (roughly 2–4 GiB available for inference). Use the original publisher weights and a trusted MIT-licensed llama.cpp release. These local weights do not require a hosted inference account or API key.

Sources:
- https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/tree/main
- https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/tree/main
- https://github.com/ggml-org/llama.cpp/blob/master/LICENSE
- https://github.com/ggml-org/llama.cpp/blob/master/tools/server/README.md

The model repository metadata was reachable (HTTP 200); the runtime release metadata request failed Windows certificate-revocation validation. No weights or runtime were installed in this check. Live model accuracy and latency remain unknown. The earlier actual Ollama connection attempt failed with PROVIDER_UNAVAILABLE, while controlled HTTP adapter tests passed.

The opt-in LivePlannerEvaluationTests uses LocalModelPlanner and ReferencePlanner with the same two synthetic evidence scenarios. It records actual structured decisions, elapsed inference time, the expected choice and match count. It requires GROWTH_LIVE_EVAL=true, GROWTH_MODEL_BACKEND=llamacpp or ollama, GROWTH_MODEL_NAME and GROWTH_MODEL_PORT for an already-running loopback model. Run the test with Maven's -Dtest=LivePlannerEvaluationTests. A disabled test is reported as skipped. A failed inference is a test failure. No deterministic fallback or mock server is used. The two cases evaluate a recent enquiry and a policy conflict; they are a smoke evaluation, not a statistically representative benchmark.

WorkerPlanner remains provider independent. The LocalModelPlanner bean is selected only for its two supported backends, leaving room to add a separate provider adapter when its eligibility and service requirements are met.
- Regression verification after provider-selection change: 21 passed, 0 failures, 1 opt-in live evaluation skipped (H2 suite).

### Final local inference and memory update

Both Qwen Q4_K_M (491400032 bytes, SHA-256 74a4da8c9fdbcd15bd1f6d01d621410d31c6fc00986f5eb687824e7b93d7a9db) and llama.cpp b13171 CPU (SHA-256 5d91f747a77f5418ba825ec7f6b7a51c31fdbada720a51ad6ba3c3982525fbef) were downloaded to ignored target storage and verified. The CPU server loaded the actual model. Initial inference selected unsupported PURCHASE evidence (3312 ms), then returned an invalid policy-conflict response. The full workflow failed INVALID_MODEL_RESPONSE before any execution. Decision menus now contain only the supported source/option pairs and STOP. Under memory pressure a 30-second timeout occurred; the worker remained in PLANNING for its bounded retry. The timeout cap is now 90000 ms and the persisted lease 105 seconds. On the repeat of the identical comparison cases, Qwen returned valid menu choices but matched 0/2 expected decisions: option 2 PURCHASE (11935 ms), and option 1 ENQUIRY despite a free-text policy prohibition (6922 ms). The reference matched 1/2. This is a small two-case smoke test, not a production quality benchmark. All free-text policy interpretations require explicit merchant review. BLOCK_FOLLOWUP remains a deterministic policy veto.

WorkerMemory projects prior execution documents into bounded context using customer/product relationships and binary lexical token cosine similarity. Relational records, JSON snapshots, relationship projection, sparse lexical vectors and event history share MySQL; no dense embedding model or dedicated vector/graph database is installed. Memory records report observed receipts without attributing purchase causality to an intervention.

The clean rebuild resolved the standard Maven packaging blocker without modifying pom.xml. Ten missing official Central JARs were retrieved and each matched its published SHA-1 digest. The offline Maven package lifecycle produced the Spring Boot executable smartdoc-ai-0.0.1-SNAPSHOT.jar (61832765 bytes). The clean H2 suite passed 22 tests with zero failures/errors and two opt-in live tests skipped (24 discovered). The new memory test verifies same-customer recall, business isolation and lexical similarity. A previous live-workflow attempt after the schema change encountered a class-introspection error; the clean rebuild eliminated the regression-suite class error.

After the clean rebuild, the real local Qwen workflow test passed. The model selected option 2 in 13086 ms and the stored stage was AWAITING_APPROVAL. Approving twice and stepping twice produced COMPLETED and exactly one synthetic interaction. The receipt-based returning-buyer count remained four. This is a successful live model-powered execution, distinct from the failed two-case quality comparison.

The final standard JAR booted on two fresh isolated MySQL 8.0.46 instances and both repetitions of the three HTTP scenarios succeeded (one approved simulation, one stock-change failure, one rejection). The persisted traces are in SUBMISSION.md. Final direct browser attempts against that JAR could not establish a DevTools endpoint in either Edge or Chrome; Chrome logged a crashpad pipe failure and self-terminated. This is an incomplete latest browser walkthrough. Prior Phase 2 direct Edge and Phase 3 bridge-based renderer verification remain the last successful UI evidence; no front-end code changed in the final inference/memory fixes.

Final isolated MySQL 8.0.46 regression verification completed: 24 tests discovered, 22 passed, 0 failures, 0 errors, and 2 opt-in live tests skipped. The file-backed restart test uses its own isolated H2 database. This includes the final memory retrieval and planner-validation changes.

## Reports & Analytics

GrowthPilot's Overview provides database-derived charts; the Reports & Analytics sidebar opens six report types (sales, retention, inventory, configured goal, AI Worker performance and monthly business summary). Select an inclusive period (up to 366 days), daily/weekly/monthly grouping, then Apply. PDF and CSV export use the same store-authorized report service; Print report uses the separate A4 print layout. CSV is UTF-8 with BOM and spreadsheet formula escaping. Exports aggregate data and omit individual customer aliases, communication preferences and enquiries.

Definitions: receipt totals and historical line prices measure recorded sales; repeat purchase uses the preceding 30-day cohort; active/inactive uses last purchase through the selected end date and the current customer register; weekly buckets start Monday. Inventory is a latest recorded snapshot (1–5 units is low), goal uses its configured window, and worker events use UTC audit dates. Report guidance is deterministic, not LLM advice or forecast. The interface labels synthetic data and simulated follow-ups. Hindi controls/labels are supported where practical; server-generated PDF report text is English (existing OpenPDF font support).

Verification: JavaScript syntax and the standalone renderer smoke test passed (`node src/test/js/reports-render.test.cjs`). Added integration assertions for receipt totals, dates, retention, ownership, PDF/CSV and invalid period. Java compilation, application startup and full browser acceptance remain pending: the environment blocked an unverified telemetry request during the earlier Maven/Spring authentication test and again during compile-only javac verification. No workaround or external disclosure was attempted. The fixed persistent preview remains configured at port 64329, but it is not confirmed online. No changes to pre-existing database records.

### Report API contract

Owner-authorized GET /api/growthworker/businesses/{business}/reports?from=2026-06-01&to=2026-06-30&kind=MONTHLY&group=WEEKLY returns aggregate chart points, summary tables, record dates and notes. Append /pdf or /csv before the query to export. Kinds: SALES, RETENTION, INVENTORY, GOAL, WORKER, MONTHLY. Groups: DAILY, WEEKLY, MONTHLY. Inclusive dates, maximum 366 days. Historical receipts count only within dates; inventory is current snapshot and worker uses actual UTC audit dates. No individual customer aliases in exports. Current Java verification remains blocked; contract is source-reviewed, not a live test result.
