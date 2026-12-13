# GrowthPilot AI — Eko assignment materials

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

## Technical blog draft

### Building a goal-driven grocery worker with Java, persistent memory and human approval

Traditional business dashboards summarize activity, but the owner still has to decide what to do. I designed GrowthPilot around a measurable repeat-purchase goal. A synthetic store begins at 40% repeat purchases in May and achieves 50% in June, with a target of 60%.

I reused the existing SmartDocAI authentication and MySQL infrastructure. The worker first retrieves an eligible cohort and filters unavailable products, stale records and contact restrictions. Its planner receives a bounded evidence document and chooses a permitted decision. A local open-weight model provides one inference approach, while deterministic ordering supplies a reproducible comparison.

The harness stores every phase and requires human approval before simulation. At execution time it rechecks prices, stock, consent and policy. A unique action key stops duplicate interventions. Outcome evaluation reads later receipts rather than assuming a message caused a new purchase. Restart tests show that pending approvals survive application shutdown.

The first Qwen test revealed a mismatch between the model's selected source and the evidence, plus malformed decisions. The harness prevented execution. I simplified the model interface to a numbered menu of supported choices and retained strict server validation. This experiment illustrates why inference, context, orchestration and execution should be independently verifiable.

The prototype is deliberately synthetic. A real pilot would require consented data, reliable receipt coverage, model evaluation at larger scale and a credible comparison group to assess incremental impact.

## LinkedIn draft

I have been building GrowthPilot AI as an autonomous worker prototype for a neighbourhood grocery store, extending my Java Spring Boot SmartDocAI project.

The worker focuses on a measurable repeat-purchase goal, evidence-based customer interventions, human approvals and persistent execution history. I've explored context engineering, local open-weight inference, structured model responses, retry and recovery mechanisms, and transaction-level duplicate prevention. I used synthetic data to test both successful and adverse workflows and retained the deterministic planner for comparison.

One of my main learnings was that a reliable AI worker depends on context, validation and measurable outcomes as much as the model itself. I'm documenting the actual inference experiments and limitations as part of the project.

#Java #SpringBoot #AIEngineering #AutonomousAgents #MySQL #LearningInPublic

## Demo video script (approximately 4 minutes)

- 0:00–0:30 — Introduce the grocery problem, sample dataset, 40% baseline, 50% measurement and 60% target. Explain that the store and interactions are synthetic.
- 0:30–1:00 — Sign in, select GrowthPilot, show customers, catalogue, receipts, policies and goal.
- 1:00–2:00 — Start a worker run. Show the planner identity, retrieved evidence and proposed action. Check the policies and approve. Show the resulting interaction and unchanged receipt-based metric. If the local model fails, show its actual failure status and use a separately labeled reference run for the successful demonstration.
- 2:00–2:45 — Demonstrate stock-change invalidation and rejection. Show zero additional interactions. Explain the persisted action key and retry/restart behavior.
- 2:45–3:15 — Show the architecture and comparison evaluation results. Explain structured choices and the model's limitations.
- 3:15–4:00 — Switch to SmartDocAI, show existing document and PDF functionality, then summarize engineering decisions, verified test counts and outstanding limitations.

Record the actual UI and actual result at each step. No claim of real business impact is made.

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

The final standard JAR was served on two fresh isolated MySQL instances and both sets of HTTP scenarios passed. Fresh direct Edge and Chrome automation failed before navigation because the DevTools endpoint never started (Chrome crashpad pipe failure). Therefore the latest direct browser walkthrough is incomplete. Earlier Phase 2 direct Edge tests verified the login, workspace switch, SmartDocAI document/PDF flow and seven GrowthPilot views. Earlier Phase 3 renderer tests through the local HTTP bridge verified worker controls and English/Hindi layouts at 390, 768 and 1280 pixels with no console or HTTP errors. Those earlier results predate the final inference/memory backend change; the frontend itself is unchanged.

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

### Demo recording checklist (4 minutes)

Before recording, open the local preview at http://127.0.0.1:8080/login.html while it is running, or start the application using the README instructions and an isolated demo schema. The temporary preview uses the reference/deterministic planner. Register an invented demo name and an email ending in example.test, and log in before capturing the screen so no password is visible. Close unrelated windows and notifications.

1. Start screen recording using Windows Snipping Tool (Record) or your preferred recorder. Capture the browser window and enable your microphone. Introduce GrowthPilot as a synthetic grocery-business worker.
2. Choose Autonomous AI Worker. Click Load sample store. Show Overview and explain the 40% baseline, 50% measured rate and 60% target. Show the customer opportunities, product catalogue, consent and policy records.
3. Select Worker and click Start worker. Wait for the proposal. Show the planner label, proposed customer, product, supporting sources and the review checkpoint. Explain the reference planner on the preview.
4. Expand the policies and review the proposed action. Tick the policy review checkbox and click Approve simulation. Wait for Completed. Show the timeline, one simulated interaction and repeat-buyer count remaining 4/8. Use Check later receipts to demonstrate reassessment.
5. Start a new run if another eligible opportunity exists. Click Reject, or in Catalogue change the selected product's units in stock to zero before approving, then show the failed/rejected state and zero new simulated interactions. For a reproducible adverse trace, use the verified traces above; a given store may have no further eligible opportunities after an action. A second newly registered synthetic merchant can load a fresh sample independently.
6. Show the actual genuine model evidence separately: in PowerShell from the repository, run Get-Content target/local-llm/live-workflow4.log | Select-String 'LIVE workflow|BUILD SUCCESS'. Show the recorded Qwen selection, 13086 ms, approval stage and one interaction. Clearly say the displayed preview uses the reference planner. Report the Qwen 0/2 and reference 1/2 quality comparison and why approval and deterministic checks remain necessary.
7. Switch workspace to SmartDocAI. Open the dashboard, create a synthetic technical project, generate documentation and open its PDF. Explain that this existing functionality shares the same login and is preserved.
8. Briefly show the architecture diagram and test counts. End with limitations and the next evaluation step (larger model and representative consented data). Stop recording, play the clip back, and check that no credentials, private data or unverified claims appear. Save the video locally for submission.

The local preview is a temporary isolated synthetic service. The original sample may be loaded again using a separate synthetic account. No real customer messages are sent.

### Final preview and browser result

The standard JAR started on a new isolated synthetic MySQL schema and returned HTTP 200 at http://127.0.0.1:8080/login.html. The preview is available while the temporary local service is running, with the reference planner selected. The final headless Edge attempts reached DevTools but timed out on Log.enable and Network.enable. A reduced DevTools attempt reached a complete renderer, then the browser stopped responding; its process log reported GPU context and crashpad failures. No fresh end-to-end direct walkthrough is claimed. The earlier successful direct Phase 2 browser and Phase 3 renderer results above still apply to the unchanged frontend. Use the preview for an interactive walkthrough.

Repository publication decision: confirm the old database credential is revoked and resolve any history cleanup before authorizing a push. The repository also has no standalone LICENSE file; the owner can decide on licensing before making it available as an open-source project.
