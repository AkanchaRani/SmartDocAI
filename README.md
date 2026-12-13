# GrowthPilot AI — Goal-Driven Autonomous AI Worker

**An evidence-grounded customer retention worker for neighbourhood grocery businesses, built by extending SmartDocAI.**

![Java 21](https://img.shields.io/badge/Java-21-ED8B00)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1)
![Frontend](https://img.shields.io/badge/Frontend-HTML%20%7C%20CSS%20%7C%20JavaScript-2563EB)
![Inference](https://img.shields.io/badge/Inference-Local%20Qwen%20%7C%20Reference-0F766E)

Technical prototype for the Eko AI Automation and Software Development internship assignment. Synthetic business data and simulated actions only.

> **Verification status:** Last completed packaged regression: **23 passed, 0 failed, 2 optional live tests skipped** (25 discovered; implementation checkpoint `69b8d6b`). The current implementation adds reports and account-restart coverage (27 Java tests in source); full Java execution and browser acceptance are pending due to an unresolved execution-environment telemetry safety block. The older executable does not include the latest reports. See [evaluation and execution traces](SUBMISSION.md). No production readiness or business uplift is claimed.

## Contents

- [Overview](#overview)
- [Business goal and success metrics](#business-goal-and-success-metrics)
- [Features and verification](#features-and-verification)
- [Assignment traceability](#assignment-traceability)
- [System architecture](#system-architecture)
- [Worker lifecycle](#worker-lifecycle)
- [Context engineering](#context-engineering)
- [Harness engineering](#harness-engineering)
- [Inference and evaluation](#inference-and-evaluation)
- [Data architecture and coordination](#data-architecture-and-coordination)
- [Technology stack and repository map](#technology-stack-and-repository-map)
- [Setup and execution](#setup-and-execution)
- [Demo workflow](#demo-workflow)
- [Screenshots](#screenshots)
- [Limitations and next steps](#limitations-and-next-steps)

## Overview

Local kirana owners often know which items sold, but not which regular buyers have stopped returning, which follow-up is appropriate, or whether an offer is supported by current stock. GrowthPilot AI organizes recorded customers, purchases, enquiries, catalogue observations and consent to help the merchant pursue a measurable retention goal.

The project extends **SmartDocAI**, a Java application for technical project documentation, API details, database schemas, generated documentation and PDF export. Both workspaces retain a shared authenticated session and explicit owner-scoped data access. Store policies may be entered directly or explicitly imported from an owned SmartDocAI generated document.

Unlike a chatbot or passive dashboard, the worker has a configured goal, bounded decision options, a persistent run state, permission checks, human approval, simulated execution and receipt-based outcome evaluation. A scheduler advances durable stages after the browser closes. The model chooses only from grounded options; it cannot call arbitrary tools or perform database writes. A merchant initiates each new run; this is not an unattended multi-campaign optimizer.

## Business goal and success metrics

| Dimension | Definition |
|---|---|
| Entrepreneur | A neighbourhood grocery retailer in Patna (synthetic example) |
| Customer problem | Previously purchasing customers stop returning; follow-up decisions lack reliable context |
| Goal | Raise June 1–30, 2026 repeat purchase rate to at least 60%, exceeding the preceding period |
| Baseline | May 2–31: 2 of 5 eligible prior buyers returned (40%) |
| Recorded measurement | June 1–30: 4 of 8 eligible prior buyers returned (50%) |
| Target gap | 10 percentage points below target; 10 points above baseline |
| Inactivity threshold | Configurable, default 30 days since last recorded purchase |
| Definition of Done | Measurement window closed, both cohorts populated, current exact rate meets target and exceeds baseline; display dates, counts and status |

**Repeat purchase rate = distinct eligible previous buyers returning during the period / distinct eligible previous buyers × 100.** Eligibility means a recorded receipt within 30 days preceding that period. Multiple receipts by one buyer count once; no denominator means unavailable. The example contains 12 fictional customers, six products and 18 receipts, with seven inactive customers. The figures are fixture measurements, not effects attributable to the worker. A simulated message never creates a receipt or raises the rate. A real pilot must validate receipt coverage, identity, consent, stock freshness, seasonal patterns and customer purchasing cycles; use a credible comparison group before attributing impact.

## Features and verification

| Area | Implemented capability | Evidence/status |
|---|---|---|
| Authentication | BCrypt migration, server sessions, CSRF, workspace switching, owner isolation | Previously tested; newest persistent account restart test pending |
| SmartDocAI | Projects, API descriptions, schema records, technical notes, document generation and PDF | Historical regression and browser verification |
| Store records | Store profiles, customers, consent/preferences, catalogue and inventory, purchase receipts, enquiries, interaction notes | Historical integration and browser tests |
| Opportunity analysis | Inactivity, relevant products, freshness checks, reason codes, grounded intervention planning | Historically tested |
| Worker | Local Qwen/reference planning, human approval/rejection, pause/resume, simulated follow-up, persistent runs and memory | Historical workflow and separate genuine model experiment |
| Reliability | Bounded retries, changed-evidence prevention, unique action key, durable recovery | Historical H2 restart and isolated MySQL adverse tests; latest restart walkthrough pending |
| Goal | Cohort rates, baseline/current/target, reassessment with later receipts | Historically tested |
| Analytics | Sales trends, repeat-rate trends, customer activity, goal comparison, top products, inventory, worker events, purchasing customers; date filters | Latest implementation; renderer checks passed, live verification pending |
| Reporting | Sales, retention, inventory, goal, worker, monthly summary; PDF, Excel-compatible CSV and A4 print | Latest implementation; integration execution and browser exports pending |
| Usability | Responsive sidebar, English/Hindi controls, loading/empty/error states | Historical browser-renderer layouts; latest charts/export layouts pending |

## Assignment traceability

| Eko requirement | Approach and source | Evidence | Verification / limitation |
|---|---|---|---|
| 1. Goal and customer understanding | [GrowthAnalysisService](src/main/java/com/akancha/smartdocai/growthworker/GrowthAnalysisService.java), [GrocerySample](src/main/java/com/akancha/smartdocai/growthworker/GrocerySample.java): defined cohorts, exact target, editable goal | Prior fixture tests: 40% baseline, 50% current, 60% target | Historical pass; assumptions not validated with real merchants |
| 2. Context engineering | [WorkerContext](src/main/java/com/akancha/smartdocai/growthworker/WorkerContext.java), [WorkerMemory](src/main/java/com/akancha/smartdocai/growthworker/WorkerMemory.java): owner-scoped receipts, enquiries, product/consent/policy checks, relevant memory | Stock, price, consent and policy change scenarios | Historical pass; free-text policy needs review, lexical memory is not dense semantic retrieval |
| 3. Harness engineering | [WorkerWorkflow](src/main/java/com/akancha/smartdocai/growthworker/WorkerWorkflow.java), [WorkerRunner](src/main/java/com/akancha/smartdocai/growthworker/WorkerRunner.java), [WorkerRun](src/main/java/com/akancha/smartdocai/growthworker/WorkerRun.java), [WorkerEvent](src/main/java/com/akancha/smartdocai/growthworker/WorkerEvent.java): state, approvals, permissions, durable retry and unique action key | Successful replay produced one interaction; H2 restart recovered pending approval | Historical pass; full current MySQL authentication restart pending |
| 4. Inference engineering | [WorkerPlanner](src/main/java/com/akancha/smartdocai/growthworker/WorkerPlanner.java), [LocalModelPlanner](src/main/java/com/akancha/smartdocai/growthworker/LocalModelPlanner.java), [ReferencePlanner](src/main/java/com/akancha/smartdocai/growthworker/ReferencePlanner.java): structured local inference and deterministic comparison | Genuine Qwen selected option 2 at 13.086s; quality 0/2 vs reference 1/2 | Genuine historic execution passed; quality experiment failed; no paid API |
| 5. Multi-model data architecture | [GrowthRepositories](src/main/java/com/akancha/smartdocai/growthworker/GrowthRepositories.java), WorkerContext, WorkerMemory: relational records, JSON evidence, documents, relationship projection, sparse lexical vectors, event history | Relevant memory retrieval and source-ID checks | Historical tests; one MySQL database, no graph DB or vector service |
| 6. Agent coordination | WorkerRunner, WorkerWorkflow, WorkerContext, WorkerPlanner and GrowthAnalysisService: specialized Java phases sharing persisted state, explicit approval handoff | Context → planning → approval → simulation → measurement trace | Historical pass; modular workflows rather than distributed agents |
| 7. Evaluation and improvement | [Workflow tests](src/test/java/com/akancha/smartdocai/growthworker/WorkerWorkflowTests.java), [restart tests](src/test/java/com/akancha/smartdocai/growthworker/WorkerRestartTests.java), [evaluation](SUBMISSION.md) | Approved delta 1; rejected and changed-stock delta 0; model failure and retry evidence | Historical pass/adverse evidence; newest suite and full browser acceptance blocked |

## System architecture

```mermaid
flowchart TD
    UI["HTML / CSS / JavaScript<br/>English and Hindi controls"] --> SEC["Spring Security<br/>Session, CSRF, owner checks"]
    SEC --> SD["SmartDocAI controllers and services"]
    SEC --> GP["GrowthPilot business and goal APIs"]
    SEC --> WC["WorkerController<br/>Owner start / approve / reject"]
    SEC --> RP["BusinessReportController"]
    SD --> DB[("MySQL<br/>Projects, stores, customers, receipts,<br/>policies, checkpoints and audit events")]
    GP --> DB
    SD -. "Explicit document import" .-> GP
    WC --> FLOW["WorkerWorkflow<br/>Durable state and validation"]
    RUN["WorkerRunner<br/>Scheduled dispatch and retry"] --> FLOW
    FLOW --> CTX["WorkerContext / GrowthAnalysisService<br/>Context and opportunity retrieval"]
    CTX --> MEM["WorkerMemory<br/>Relevant prior outcomes"]
    CTX --> DB
    MEM --> DB
    FLOW --> PLAN["WorkerPlanner interface"]
    PLAN --> REF["ReferencePlanner<br/>Deterministic"]
    PLAN --> LLM["LocalModelPlanner<br/>Qwen via loopback llama.cpp / Ollama"]
    REF --> FLOW
    LLM --> FLOW
    FLOW --> APPROVAL["Persisted human review checkpoint"]
    APPROVAL --> WC
    FLOW --> EXEC["Server-authorized simulated interaction<br/>Revalidate + evaluate receipts"]
    EXEC --> DB
    FLOW --> DB
    RP --> AGG["BusinessReports<br/>Recorded aggregates / PDF / CSV"]
    AGG --> DB
```

The report renderer and export service share owner authorization and business records. The model has neither unrestricted SQL access nor external messaging authority.

## Worker lifecycle

```mermaid
flowchart TD
    G["Goal configured; merchant starts"] --> P["PENDING"]
    P --> A["ANALYZING: retrieve context<br/>rank eligible opportunities"]
    A -->|No eligible action| DONE["COMPLETED / no action"]
    A --> PL["PLANNING: bounded structured decision"]
    PL -->|Retryable provider failure| RETRY["Persist attempts + retry time"]
    RETRY -->|Within budget| PL
    RETRY -->|Limit reached| FAIL["FAILED"]
    PL -->|Invalid or unsupported| FAIL
    PL -->|Valid stop| DONE
    PL -->|Grounded plan| W["AWAITING_APPROVAL"]
    W -->|Reject| REJ["REJECTED / no action"]
    W -->|Approve and review policies| V["Revalidate evidence, consent, stock and goal"]
    V -->|Changed| FAIL
    V -->|Valid| X["EXECUTING<br/>Revalidate again; unique action key"]
    X -->|Evidence changed| FAIL
    X -->|Commit one simulated interaction| M["Measure recorded receipts"]
    M --> C["COMPLETED / outcome state"]
    C -->|Later receipt / reassess| M
    C -. "Merchant starts another run" .-> G
```

Pause and resume preserve a run rather than replacing it. The scheduler retrieves due stages after restart; pending approvals wait for the authorized owner. Rejections suppress repeated proposals for the same customer/goal window. Previously completed actions are guarded by a unique database action key and transactionally recorded execution. A completed interaction does not imply a sale; reassessment reads receipts. See [workflow details](GROWTHPILOT.md).

## Context engineering

- Retrieve only the signed-in owner's store and referenced customer/product records. Prioritize recent open product enquiries, then recent purchase lines; deterministic ties use record identifiers.
- Keep recent receipts, enquiries and interaction references bounded. Match consent and channel preferences; exclude contradictory preferences, opt-outs and missing information.
- Check positive stock, reliable price and stock observation no more than seven days old. Product recommendations carry their actual evidence IDs, not invented prices.
- Preserve historical receipt prices independently of current inventory prices. Stale or inconsistent observations carry explicit reasons.
- Treat customer text and policies as evidence, not execution commands. Explicit `BLOCK_FOLLOWUP` policy title is a deterministic veto; human review is needed for arbitrary free-text conditions.
- Recall up to three relevant previous outcomes via customer and product relationships and sparse product-name lexical cosine similarity. Decisions, evidence and outcome records persist across runs.

## Harness engineering

| Safeguard | Implementation |
|---|---|
| Structured tool contract | WorkerPlanner returns a bounded choice (tool, option, evidence basis) or STOP. Only the server harness invokes action logic. |
| Authorization | Session and CSRF checks, business ownership, server-derived run owner and scoped referenced records |
| Approval | Human reviews the draft and policies; reject, pause or resume using authorized run endpoints |
| Checkpoints | PENDING, ANALYZING, PLANNING, AWAITING_APPROVAL, EXECUTING, COMPLETED, FAILED, REJECTED plus paused flag |
| Retry | Bounded three attempts, persisted retry time and lease; timeout/malformed/provider failures handled explicitly |
| Revalidation | Goal, prices, stock, consent and policies checked again before simulated execution |
| Duplicate prevention | Request key, unique store/customer/goal action key and atomic interaction/checkpoint transaction |
| Audit | Persisted run event timeline and outcome state; reassess actual recorded receipts |

Public API paths and report parameters are documented in [GROWTHPILOT.md](GROWTHPILOT.md). No real outreach, payment or unrestricted database tool exists.

## Inference and evaluation

| Consideration | Local Qwen2.5-0.5B-Instruct Q4_K_M | Deterministic reference |
|---|---|---|
| Planner | Genuine llama.cpp JSON-schema response selects a numbered option | Rule-based ranked evidence selection |
| Decision quality (two synthetic cases) | 0/2 expected decisions | 1/2 expected decisions |
| Measured inference latency | 11.935s and 6.922s; separate approved run 13.086s | Not separately timed |
| Cost | Local CPU/RAM and disk; no paid API | No local model server or API fee |
| Privacy | Loopback model endpoint; synthetic evidence remains local | No inference server |
| Best use | Experiment with structured model decisions | Arithmetic, permissions, validation and predictable baseline |

The genuine model run reached approval and completed exactly one simulation. It does not establish general model reliability. Earlier invalid responses and a timeout motivated the constrained menu and bounded lease. A model and the rule planner both missed a free-text policy prohibition in the small comparison. The explicit veto and human review are necessary. No deterministic response is represented as LLM output.

### Measured historical execution traces

| Case | Recorded state / result | Simulated interaction delta |
|---|---|---:|
| Approved reference plan and replay | COMPLETED / AWAIT_NEW_RECEIPTS | 1 |
| Stock changed before approval | FAILED / EVIDENCE_CHANGED | 0 |
| Merchant rejection | REJECTED / OWNER_REJECTED | 0 |
| Earlier unavailable local provider | FAILED / PROVIDER_UNAVAILABLE after 3 attempts | 0 |
| Genuine local Qwen approved flow | Completed once, returning-buyers count remained 4 | 1 |

See [actual event sequences, experimental failures and evaluation](SUBMISSION.md). Latest source contains 27 Java tests; the latest reports and account restart tests were added after the 25-test packaged regression. The standalone frontend report renderer check passed; this is not browser/API acceptance.

## Data architecture and coordination

| Representation | Use |
|---|---|
| Relational MySQL | Users, stores, products, customers, receipts, goal and interactions |
| Documents and JSON | Explicit store policies, evidence snapshots, measured results and generated SmartDocAI documents |
| Relationships | Customer-to-product, receipt and enquiry links, prior action context |
| Sparse lexical vectors | Product-name token similarity for bounded memory selection |
| Execution history | Durable run state, attempt timestamps, approval events and outcome |

Multiple engines are unnecessary at this prototype scale. Specialized Java workflows coordinate through a single persisted state and server-authorized handoffs. A dedicated semantic index and distributed agents would add operational complexity without demonstrated value for this small dataset.

## Technology stack and repository map

| Layer | Technology |
|---|---|
| Server | Java 21, Spring Boot 3.5, Spring MVC, Spring Security, Spring Data JPA |
| Persistence | MySQL 8; isolated H2 in standard tests |
| Interface | HTML, CSS and vanilla JavaScript, no frontend build tool required |
| Inference | Local Qwen through llama.cpp or compatible Ollama endpoint, deterministic reference |
| Export | OpenPDF, UTF-8 CSV, browser A4 print stylesheet |
| Build/test | Maven wrapper, JUnit, Spring MockMvc, Node renderer smoke test |

```text
src/main/java/com/akancha/smartdocai/
  config/ controller/ service/ repository/ entity/ dto/   SmartDocAI + shared auth
  growthworker/                                          Business, worker, reports
src/main/resources/
  application.properties                                 Environment-backed config
  static/                                                Both web workspaces
src/test/java/                                           Regression and live opt-in tests
src/test/js/                                             Renderer smoke test
README.md                                                Overview and setup
GROWTHPILOT.md                                             Workflow / API / engineering notes
SUBMISSION.md                                             Technical evaluation and evidence
.env.example                                              Configuration template
```

## Setup and execution

### Prerequisites

Java 21 or compatible newer JDK, MySQL 8, Git and Maven (or Maven wrapper). Node is optional for the standalone renderer test. Use local synthetic data and a dedicated development database. Do not commit passwords or model files.

The current development environment has an unresolved Java telemetry safety restriction. Only execute Java after the environment is verified safe; do not disable security controls. The commands below are normal setup for an authorized environment, not a claim that the latest build ran.

### 1. Clone and configure

```powershell
git clone https://github.com/AkanchaRani/SmartDocAI.git
cd SmartDocAI
git switch feature/autonomous-ai-worker
```

The feature branch will be available on GitHub only after publication approval. Create an empty MySQL schema such as `smartdocai_demo` and a scoped database user through your local MySQL administration tool. Do not use an existing production database. Set environment variables in your shell (example placeholders):

```powershell
$env:SMARTDOC_DB_URL = 'jdbc:mysql://localhost:3306/smartdocai_demo'
$env:SMARTDOC_DB_USER = '<local database user>'
$env:SMARTDOC_DB_PASSWORD = '<local database password>'
$env:GROWTH_MODEL_BACKEND = 'reference'
```

See [.env.example](.env.example). Hibernate uses `update`; maintain the same database for account persistence. Set `SMARTDOC_SECURE_COOKIE=true` for HTTPS deployments. For an existing legacy database, back up securely, stop older app instances, rotate historically exposed credentials and allow the BCrypt migration to complete. Keep any pre-migration backup restricted.

### 2. Build and test

```powershell
.\mvnw.cmd package
# with dependencies already cached:
mvn -o package
node src/test/js/reports-render.test.cjs
```

The standard test profile uses an isolated H2 database. Optional live tests are skipped unless explicitly enabled. Do not run a test profile against real customer data. The last finished regression preceded the latest report and authentication restart tests.

### 3. Start the application

```powershell
java -jar target/smartdoc-ai-0.0.1-SNAPSHOT.jar
```

Open [http://localhost:8080/](http://localhost:8080/). Register with synthetic details, sign in and choose a workspace. Reuse the same DB configuration after restart. Existing local checkout only: `Start-LocalPreview.ps1` reuses an explicitly imported isolated persistent preview on port 64329; it is not required for a fresh clone and is not currently verified online.

### 4. Optional local Qwen inference

The reference planner requires no model download. To reproduce the local experiment, obtain a trusted [llama.cpp release](https://github.com/ggml-org/llama.cpp/releases) and official [Qwen2.5-0.5B-Instruct GGUF](https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF) (Q4_K_M). Check publisher integrity information; store the model and executable outside tracked paths. CPU-only inference needs additional free RAM and disk; previous weight size was about 491 MB, and a rough 1–2 GiB free RAM estimate is not a measured peak.

Start the local server using its documented compatible executable (adjust paths):

```powershell
& '<path-to-llama-server.exe>' -m '<path-to-Qwen-GGUF>' --host 127.0.0.1 --port 11434 --ctx-size 2048
```

In the app shell, select the model/server name exposed by that endpoint:

```powershell
$env:GROWTH_MODEL_BACKEND = 'llamacpp'
$env:GROWTH_MODEL_NAME = 'qwen2.5-0.5b'
$env:GROWTH_MODEL_PORT = '11434'
$env:GROWTH_MODEL_TIMEOUT_MS = '90000'
java -jar target/smartdoc-ai-0.0.1-SNAPSHOT.jar
```

Alternatively, use a compatible local Ollama server and set backend to `ollama` with the actual installed model name. No cloud API key or external payment is required. Run opt-in evaluation only with a functioning eligible local model:

```powershell
$env:GROWTH_LIVE_EVAL = 'true'
mvn '-Dtest=LivePlannerEvaluationTests,LiveWorkerWorkflowTests' test
```

Do not interpret an opt-in quality assertion failure as a passing model benchmark. Clear the opt-in flag for normal regression testing.

## Demo workflow

1. Sign in → Autonomous AI Worker → Load sample store. Review goal and recorded rate.
2. Customers → catalogue → transactions → store policies; review evidence and permissions.
3. Worker → Start worker → inspect planner identity and evidence → review policies → Approve simulation. Check timeline and receipt-based outcome.
4. Fresh synthetic scenarios: reject a proposal, or change selected inventory before approval and inspect failure. Pause/resume, restart and verify no duplicate action.
5. Overview → Analytics; choose dates and grouping. Reports & Analytics → select report and preview → PDF/CSV/Print. These newest exports await live acceptance.
6. Switch workspace to SmartDocAI → create synthetic technical project → generate documentation and PDF.

## Screenshots

The following existing SmartDocAI screenshots are historical UI captures, not screenshots of the newest GrowthPilot release. No new browser capture is represented as verified.

| SmartDocAI dashboard | Documentation generation |
|---|---|
| ![Historical SmartDocAI dashboard](src/main/java/image/dashboard.png) | ![Historical documentation generation](src/main/java/image/generate.png) |

## Limitations and next steps

- Synthetic business measurements and simulated actions cannot show actual retention impact or revenue growth.
- Lightweight local Qwen quality is limited; unrestricted policy interpretation requires human judgment. The default deterministic planner is not LLM output.
- One intervention per run; repeated runs need merchant initiation. No autonomous multi-campaign scheduling or real messaging.
- Inventory is the latest recorded observation, not a reconstructed historical stock ledger. Goal dates, receipt dates and UTC audit timestamps are distinct.
- Report controls support Hindi where practical; PDF text uses existing English font support. Latest browser acceptance and exports remain pending.
- Low connectivity requires online writes; larger businesses need pagination, more selective retrieval and load testing.
- Current Java execution blocker prevents latest packaging, 27-test regression and persistent MySQL restart acceptance. Existing evidence is dated, not re-run.

**Further reading:** [Technical workflow and API](GROWTHPILOT.md) · [Architecture, execution traces and evaluation](SUBMISSION.md)

This repository intentionally excludes private submission drafts, recordings, real credentials, database copies, model weights, jars and generated logs. Historical credential revocation must be confirmed before publishing the branch.
