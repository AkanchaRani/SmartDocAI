# GrowthPilot AI — Eko assignment materials


## Current acceptance review - implementation checkpoint 18a5150 (13 December 2026)

Historical measured results below do not certify the current binary. Last completed Maven suite: 25 discovered, 23 passed, 2 opt-in live skipped, 0 failures/errors. Current source: 27 Java tests; new restart and report tests have not completed. The previous JAR predates analytics. JavaScript syntax and standalone report renderer passed, not live browser/API verification.

Java execution remains blocked by an unverified outbound telemetry request during Maven/Spring and compile-only javac. Static diagnosis: Oracle JDK 25.0.1, Maven 3.9.16 uses JAVA_HOME directly, PATH java/javac are identical Oracle launcher binaries. No documented Usage Tracker configuration, no custom Maven extensions or startup scripts, no Java agent environment variables, no external telemetry integration found in source. Maven default HTTP blocker only; Qwen adapter loopback-only. Windows audit access denied; exact process, destination and payload unknown. Do not bypass restriction. No new Java execution claimed.

Persistent MySQL copy and encrypted local credentials remain ignored under .local-preview; original database intact. Configured URL http://127.0.0.1:64329/ is not confirmed online. Ordinary fresh install uses separately configured MySQL and port 8080. After the environment verifies Java safe, follow README, run all tests and verify browser. Feature scope frozen.

| Original Eko requirement | Evidence and status |
|---|---|
| 1. Goal/customer understanding | Historically verified synthetic grocery, 40% baseline, 60% target, 50% measurement; DoD/assumptions in GROWTHPILOT.md. |
| 2. Context | Historically tested scoped evidence, consent, stock, policy and sparse lexical memory; current regression pending. |
| 3. Harness | Approval/rejection, retries, idempotency, audits and H2 restart verified previously; current MySQL account restart and full browser recovery pending. |
| 4. Inference | Genuine Qwen 13.086 s, one simulation, quality 0/2 vs reference 1/2; cost/latency/privacy below. Current rerun blocked. |
| 5. Multi-model data | Structured records, policy/evidence documents, lexical vector projection, relationships and history; no separate graph/vector database. |
| 6. Coordination | Specialized Java workflows and shared durable state with human handoff, historically tested. |
| 7. Evaluation | Historical success and two adverse cases below; current acceptance blocked. |
| Technical deliverables | README.md, GROWTHPILOT.md and this document: setup, diagram, workflow, traces, evaluation, learning. |
| Communication materials | Separate local drafts; author must confirm personal claims and record actual demo. |
| GitHub and video | Not pushed, video not recorded. Historical credential revocation must be confirmed before publication. |

Pending browser checklist: register/login/logout/restart and stored records; both workspaces; eight charts and six reports; date filters, PDF/CSV/A4 print; language, 390/768/1280 layouts; success, rejection, changed-stock failure, corrected-stock recovery, restart/no duplicates, measured outcome. Distinguish live Qwen from reference planner.
## Product description

GrowthPilot is a goal-driven worker for a small synthetic grocery store in Patna. It helps the owner understand which previous buyers have not returned, checks whether a relevant product is available and whether the customer has granted contact permission, and proposes a follow-up with supporting evidence. The owner can approve, reject or pause the run. The worker records only a simulated interaction, checks later receipts and retains a persistent execution history. SmartDocAI remains available through the shared login and workspace selection.

## Architecture

```mermaid
flowchart TD
    A["Merchant goal and store records"] --> B["Context and opportunity analysis"]
    B --> C["WorkerPlanner interface"]
    C --> D["Local LLM or reference planner"]
    D --> E["Validate choice and source"]
    E --> F["Owner approval"]
    F --> G["Revalidate and simulate"]
    G --> H["Receipt-based evaluation"]
    H --> I["Persistent runs and events"]
    I --> B
```

The shared Spring Boot security layer scopes every business operation to the authenticated owner. MySQL stores structured business entities and their relationships, evidence documents, goal metrics, execution checkpoints and event history. The memory projection recalls up to three relevant previous outcomes, using same-customer and same-product relationships and cosine similarity of sparse lexical product-name vectors. This is a lightweight multi-model design within a single database. Dense semantic embeddings, a dedicated graph engine and distributed agents remain future work. The planner selects a numbered decision from grounded options; the harness retains execution authority. Store policies are human-reviewable text; the explicit BLOCK_FOLLOWUP title disables outreach.

## Assignment coverage

This mapping uses the Eko requirements supplied in the conversation, with coverage limited to this prototype.

| Requirement | Implementation and evidence |
|---|---|
| Measurable business goal and continuous improvement | Repeat-purchase cohort, baseline, target and measurement period; later receipts and reassessment. |
| Context engineering | Bounded business-scoped customer, product, receipt, enquiry, policy and historical memory retrieval; consent, freshness and stock checks. |
| Harness engineering | Durable stages, policy review, authorized tools, bounded retries, leases, transactional duplicate prevention and restart tests. |
| Inference engineering | Provider-independent structured decision API; local Qwen adapter and deterministic comparison; live results below. |
| Multi-model data architecture | Relational business records, JSON evidence, relationship traversal, sparse lexical vectors and durable events. |
| Multi-agent orchestration | Specialized Java context, planner, validation, execution and outcome phases share the persisted workflow. |
| Human assistance and measurable execution | Owner approval/rejection/pause/resume; simulated interaction with evidence, outcome and next-step state. |

## Evaluation and execution traces

Synthetic sample: 12 customers, 6 products, 18 receipts. May baseline 2/5 (40%); June measurement 4/8 (50%); target 60%. Seven customers meet the configured 30-day inactivity threshold. The model and reference planner are evaluated against identical synthetic evidence. No real messages or production payment calls occur.

Previously verified HTTP scenarios on isolated MySQL:

| Scenario | Observed outcome | Interaction delta |
|---|---|---:|
| Valid proposal, approval, replay of start and approval | COMPLETED / AWAIT_NEW_RECEIPTS | 1 |
| Stock changed to zero before approval | FAILED / EVIDENCE_CHANGED | 0 |
| Merchant rejected the proposal | REJECTED / OWNER_REJECTED | 0 |

The completed simulation left the measured rate at 4/8. The restart integration test closed and reopened Spring with a temporary file-backed H2 database, recovered pending approval and executed once. Controlled tests change price, consent and policy, reject malformed decisions and test retries and ownership. The real missing Ollama endpoint previously recorded three attempts and ended PROVIDER_UNAVAILABLE with no interaction.

First genuine Qwen experiment: the recent-enquiry case selected option 1 with PURCHASE evidence, while ENQUIRY was expected and selected by the reference. It took 3312 ms. The policy-conflict case returned INVALID_MODEL_RESPONSE. The actual worker reached FAILED with INVALID_MODEL_RESPONSE after 10252 ms. The second experiment simplified the decision schema; limited available memory caused a 30-second provider timeout. The worker stayed PLANNING for retry. The final repeat uses a bounded 90-second timeout and a matching longer lease.

## Learning note

The goal must be defined in measurable terms before planning. Reliable source records matter more than expansive prompts. Model output is probabilistic, so a constrained decision interface and server-side evidence checks reduce the risk of unsupported actions. A transactionally committed action key and audit events protect against request replay and interrupted execution. A later return can be observed but does not prove the follow-up caused it. The small local model trades inference quality for CPU feasibility.

### Latest live comparison (Qwen2.5-0.5B-Instruct Q4_K_M on CPU)

| Scenario | Actual model choice | Reference choice | Expected | Model latency |
|---|---|---|---|---:|
| Recent enquiry | Option 2 PURCHASE | Option 1 ENQUIRY | Option 1 ENQUIRY | 11935 ms |
| Free-text policy prohibits contact | Option 1 ENQUIRY | Option 1 ENQUIRY | STOP | 6922 ms |

Qwen matched 0/2; reference matched 1/2. Both model responses were valid menu choices. Neither planner can be trusted to interpret every arbitrary policy correctly; explicit policy veto and human review protect execution. The quality comparison failed its expected-decision assertion. This result is retained as an actual limitation.

Standard Maven package is now verified: 22 regular H2 tests passed, zero failures/errors, two opt-in live tests skipped (24 discovered). The executable JAR is 61832765 bytes. The dependency blocker was solved using checksummed official Maven Central artifacts and a rebuild of generated classes. No runtime dependencies or paid services were introduced.

**Successful live model execution.** The latest LiveWorkerWorkflowTests run used the actual llama.cpp/Qwen endpoint, reached AWAITING_APPROVAL with selected option 2 in 13086 ms, and passed. Replayed approvals and duplicate execution steps produced exactly one simulated interaction; the measured returning buyers stayed four. The model quality comparison remains 0/2 and is reported separately.

### Final packaged MySQL execution traces

These events were captured from the live HTTP run history on the standard packaged JAR and a newly isolated MySQL schema. The reference planner was deliberately selected for the three reproducible execution cases.

- Success, delta 1: START → READ_GOAL → RETRIEVE_CONTEXT → CHECK_CATALOGUE → CHECK_PERMISSION → CHECK_POLICIES → PRIORITIZE_COHORT → PLAN_ATTEMPT → BASIS_ENQUIRY → PREPARE_FOLLOWUP → REQUEST_APPROVAL → OWNER_APPROVED → SIMULATE_FOLLOWUP → RECORD_SIMULATED_INTERACTION → MEASURE_GOAL → AWAIT_NEW_RECEIPTS.
- Stock changed, delta 0: START → READ_GOAL → RETRIEVE_CONTEXT → CHECK_CATALOGUE → CHECK_PERMISSION → CHECK_POLICIES → PRIORITIZE_COHORT → PLAN_ATTEMPT → BASIS_ENQUIRY → PREPARE_FOLLOWUP → REQUEST_APPROVAL → EVIDENCE_CHANGED.
- Rejected, delta 0: START → READ_GOAL → RETRIEVE_CONTEXT → CHECK_CATALOGUE → CHECK_PERMISSION → CHECK_POLICIES → PRIORITIZE_COHORT → PLAN_ATTEMPT → BASIS_ENQUIRY → PREPARE_FOLLOWUP → REQUEST_APPROVAL → OWNER_REJECTED.

The standard JAR started successfully and served all three API scenarios. The live Qwen H2 integration test is a separate genuine model-powered success.

### Browser verification status

The final standard JAR was served on two fresh isolated MySQL instances and both sets of HTTP scenarios passed. Fresh direct Edge and Chrome automation failed before navigation because the DevTools endpoint never started (Chrome crashpad pipe failure). Therefore the latest direct browser walkthrough is incomplete. Earlier Phase 2 direct Edge tests verified the login, workspace switch, SmartDocAI document/PDF flow and seven GrowthPilot views. Earlier Phase 3 renderer tests through the local HTTP bridge verified worker controls and English/Hindi layouts at 390, 768 and 1280 pixels with no console or HTTP errors. Those earlier results predate the final inference/memory backend change; the frontend at that historical checkpoint was unchanged; subsequent changes require new verification.

The recorded direct-browser blockers and the 0/2 model quality score are limitations to disclose in the final demo. Do not claim that the model reliably interprets policies or that a real customer returned because of an intervention.

**Final regression verification:** 22 regular tests passed on H2 and 22 passed with the isolated MySQL 8.0.46 configuration. Each run discovered 24 tests, with 2 opt-in live tests skipped and zero failures or errors. The dedicated live-model workflow passed separately. The restart regression uses isolated file-backed H2.

## Final readiness review (checkpoint 1fb1851)

The source and recorded test evidence were reviewed against the seven requirement areas above. References for the reviewer:

- Goal and customer evidence: GrowthAnalysisService, GrowthDtos, GrowthPilotTests.
- Context and multi-model memory: WorkerContext, WorkerMemory, GrowthRepositories and the relevant-outcome memory test. The vector representation is sparse lexical overlap and relationships are relational projections; no dense embeddings or separate graph database are claimed.
- Harness, specialized workflow and human assistance: WorkerWorkflow, WorkerRunner, WorkerRun, WorkerEvent, WorkerController, WorkerWorkflowTests and WorkerRestartTests. These are coordinated Java roles with one planner invocation per run.
- Inference: WorkerPlanner, LocalModelPlanner, ReferencePlanner, LocalModelPlannerTests, LivePlannerEvaluationTests and LiveWorkerWorkflowTests. Genuine Qwen execution passed; the two-case decision quality comparison failed, as recorded above.
- SmartDocAI preservation: WorkspaceSecurityTests verifies registration, login, workspace switching, project/document/PDF behavior and authorization boundaries.

The final packaged artifact, H2/MySQL suites and live Qwen results were checked against existing logs. No new inference or regression experiment was needed for this review.

### Pre-push security review

The current tracked configuration reads credentials from environment variables. The example configuration and README use placeholders. The tracked-file and history pattern checks found no common API token or private-key format. This is a targeted scan, not a guarantee that every possible secret format was detected. The local Qwen weights, runtime, JAR, logs, isolated database files and local .env are ignored. No model or large binary is tracked; the largest reachable blob is an existing signup screenshot (130971 bytes). Existing UI screenshots show the author's first name and an example project name, with blank login and registration fields.

A literal database password assignment exists in historical commit e51d4e8 and is already reachable from origin/main. Its value is redacted. Treat it as exposed and rotate it if it is still used; verify its revocation before publishing. History cleanup across remote branches would require a separately coordinated decision. The current review neither prints the value nor changes database accounts or Git history.

## Independent benchmark review — DukaanPilot AI

Reference: https://github.com/alexaman000/dukanpilot (public README and repository documentation listing, reviewed 13 December 2026). Its documented capabilities are self-reported; we did not run the other application or reuse its code, assets, datasets or documentation.

| Area | Reference's documented approach | GrowthPilot comparison and decision |
|---|---|---|
| Business analytics | Revenue goals, period-filtered financial KPIs and product charts | Repeat-purchase goal remains the assignment focus. Added recorded receipt sales, average receipt, count of out-of-stock records and baseline/current/target chart. No missing expense or margin data is invented. |
| Planning and learning | Multi-action strategies and bounded cyclic replanning with simulated uplift | One grounded action per run. Actual recorded receipts determine outcome. Persistent memory and next-step guidance inform the next merchant-started run. Automatic multi-action replanning remains outside this prototype. |
| Approval and recovery | Persisted interrupt/resume, subset revision and recovery | MySQL stage persistence, approval/rejection, pause/resume, bounded retries and atomic unique action key. One action needs only one decision. |
| Activity visualization | Workflow timeline, run history and action outcomes | Added real stage progress, explicit planner identity, evidence, status and next-step guidance beside the goal. |
| Shopkeeper usability | Plain-language summary and bilingual voice briefing | Responsive sidebar, simple cards, clear store controls and English/Hindi text. Voice and external messaging services are optional and remain out of scope. |
| Tests and documentation | README reports 66 tests and separate architecture/recovery materials | GrowthPilot reports actual regular tests and separate live evaluations, an original architecture diagram, traces and learning report. Test counts are not directly comparable across different scopes. |
| Practical limitations | Simulated environment, external model and optional TTS | Browser-based lightweight Java application, local Qwen and reference mode, synthetic data. Writes require connectivity and genuine model quality is limited. |

Inference comparison: the reference planner has no model-server or API fee. Local Qwen requires a downloaded model and CPU/RAM but no paid API or external business-context transfer. Measured inference latency was 11.935 s and 6.922 s on the two quality cases; deterministic latency was not separately measured. The reference scored 1/2 and Qwen 0/2, while the genuine Qwen worker execution passed. These are small synthetic experiments. Deterministic code remains preferable for arithmetic, permissions, validation and exactly-once execution. The successful inference does not demonstrate real-world business uplift.

Personal contribution and AI-assisted writing: the blog draft reflects observed repository changes and actual logs. The author should verify the first-person wording and add their own specific contribution to the collaborative PulseRoute project, teammates' roles, how they reviewed AI-generated suggestions and what they personally researched or edited. Those details have not been assumed from the repository or filled with fabricated claims.
