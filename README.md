<div align="center">

<img src="docs/readme/banner.svg" alt="GrowthPilot AI — From Business Goals to Autonomous Action. Extending SmartDocAI with an evidence-grounded customer retention worker." width="100%">

<br>

[![Java 21](https://img.shields.io/badge/Java-21-0B2438?style=flat-square&logo=openjdk&logoColor=white)](#technology-stack)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-047857?style=flat-square&logo=springboot&logoColor=white)](#technology-stack)
[![MySQL](https://img.shields.io/badge/MySQL-8-0F766E?style=flat-square&logo=mysql&logoColor=white)](#technology-stack)
[![Maven](https://img.shields.io/badge/Build-Maven-0B2438?style=flat-square&logo=apachemaven&logoColor=white)](#quick-start)
[![Qwen](https://img.shields.io/badge/Inference-Local%20Qwen-047857?style=flat-square)](#evaluation)

**A goal-driven autonomous worker for neighbourhood grocery stores.**<br>
Find customers who stopped returning, ground follow-ups in real records, ask the owner before acting, and measure progress from receipts.

[Overview](#overview) · [Features](#features) · [Architecture](#architecture) · [AI Worker](#ai-worker) · [Evaluation](#evaluation) · [Quick Start](#quick-start)

</div>

---

<table>
<tr>
<td width="33%"><strong>Goal-driven automation</strong><br><sub>Measurable retention, not an open-ended chat.</sub></td>
<td width="33%"><strong>Context-aware intelligence</strong><br><sub>Grounded product, customer and policy evidence.</sub></td>
<td width="33%"><strong>Human-in-the-loop</strong><br><sub>Review, approve or reject every simulated intervention.</sub></td>
</tr>
<tr>
<td><strong>Persistent execution memory</strong><br><sub>Durable checkpoints, outcomes and recovery.</sub></td>
<td><strong>Local LLM inference</strong><br><sub>Qwen experiment alongside a deterministic baseline.</sub></td>
<td><strong>Business outcome measurement</strong><br><sub>Recorded purchases, not invented uplift.</sub></td>
</tr>
</table>

> **Engineering status:** Earlier packaged build: **23 passed · 0 failed · 2 optional live tests skipped**. The latest source has 27 Java tests; full Java execution and browser acceptance are pending due to an unresolved environment telemetry safety restriction. The older verified artifact (checkpoint `69b8d6b`) does not include the latest analytics/reports. [Read actual evidence and limitations →](SUBMISSION.md#current-acceptance-review---implementation-checkpoint-18a5150-13-december-2026)

## Overview

A local grocery owner knows which items sold, but may not know which previous buyers have stopped returning, how to respond to an enquiry, or whether a follow-up is supported by available stock. GrowthPilot AI extends the existing **SmartDocAI** project to turn those records into a bounded, reviewable action.

The worker is more than a dashboard or chatbot: it pursues a configured measurable goal, selects an evidence-grounded intervention, persists state across runs, waits for human approval, simulates execution and reassesses recorded outcomes. Each run handles one intervention. The merchant initiates further runs.

### One application • Two independent workspaces

<p align="center"><img src="docs/readme/workspaces.png" width="88%" alt="Actual historical workspace selection screen with SmartDocAI and GrowthPilot AI choices"></p>

| **SmartDocAI** — technical documentation | **GrowthPilot AI** — business growth |
|---|---|
| Projects, API and schema details, technical notes, generated documentation and PDF exports. | Stores, product catalogue, customers, receipts, measurable goals, opportunities and autonomous worker. |
| Existing Java workspace preserved. | Explicit policy import from owned SmartDocAI documents; shared authentication and scoped data. |

### The merchant journey

```mermaid
flowchart LR
  G["Set business goal"] --> I["Find inactive buyers"] --> C["Analyze purchase evidence"] --> P["Propose follow-up"] --> H{"Owner approval"}
  H -->|Approve| E["Simulate action"] --> M["Measure receipts"]
  H -->|Reject| R["Stop safely"]
  classDef green fill:#D1FAE5,stroke:#047857,color:#064E3B
  classDef navy fill:#E2E8F0,stroke:#334155,color:#0F172A
  classDef amber fill:#FEF3C7,stroke:#B45309,color:#78350F
  class G,I,C,P,E,M green
  class H amber
  class R navy
```

### Product showcase

<table>
<tr>
<td width="50%"><strong>Store overview</strong><br><img src="docs/readme/growthpilot-overview.png" alt="Actual historical GrowthPilot overview with recorded sales, customers and goal"></td>
<td width="50%"><strong>Worker approval checkpoint</strong><br><img src="docs/readme/growthpilot-approval.png" alt="Actual historical GrowthPilot deterministic plan, evidence and owner review"></td>
</tr>
<tr>
<td><sub>Recorded business data and repeat-purchase goal.</sub></td>
<td><sub>Grounded options and a human-in-the-loop checkpoint.</sub></td>
</tr>
<tr>
<td><strong>SmartDocAI dashboard</strong><br><img src="src/main/java/image/dashboard.png" alt="Existing historical SmartDocAI dashboard"></td>
<td><strong>Document generation</strong><br><img src="src/main/java/image/generate.png" alt="Existing historical SmartDocAI document generation view"></td>
</tr>
</table>

<sub>Genuine earlier application captures from historical verification; data is synthetic in GrowthPilot. They do not depict or verify the newest reports release. Click images to inspect at full size.</sub>

---

## Business goal

<img src="docs/readme/goal-metrics.svg" alt="Synthetic repeat-purchase baseline 40 percent, observed 50 percent, target 60 percent not met." width="100%">

| Metric | Historical synthetic records |
|---|---|
| Baseline • May 2–31, 2026 | 2 of 5 eligible buyers returned (40%) |
| Measurement • June 1–30, 2026 | 4 of 8 eligible buyers returned (50%) |
| Target | At least 60%; not reached |
| Store dataset | 12 fictional customers · 6 products · 18 receipts · 7 inactive buyers |

**Success criterion:** distinct prior buyers returning during a defined period ÷ distinct eligible prior buyers × 100. Eligibility means a recorded purchase within the preceding 30 days; multiple receipts count once. **Definition of Done:** measurement window closed, valid denominators, exact rate meets target and exceeds baseline, with counts and dates displayed. No denominator means unavailable.

These are **synthetic historical business measurements, not AI-generated improvements**. A simulated follow-up does not create a purchase. A real pilot must validate receipt coverage, identity, consent, stock freshness, purchase cycles and seasonal effects, and use a comparison group before claiming causal impact. [Full goal definition and assumptions →](GROWTHPILOT.md#business-goal)

## Features

| Capability | What it does |
|---|---|
| **Business intelligence** | Store profiles, digital catalogue, observed stock, actual receipt prices, customers, enquiries and interaction history. |
| **Autonomous AI Worker** | Configured goal, opportunity ranking, bounded structured planning, evidence checks and persisted execution memory. |
| **Customer retention** | Configurable inactivity detection, relevant prior purchases and open enquiries, consent-aware follow-ups. |
| **Human-controlled execution** | Policy review, approval/rejection, pause/resume, simulated interaction and receipt-based reassessment. |
| **Security and reliability** | BCrypt, shared sessions, CSRF, owner-scoped APIs, bounded retries, changed-evidence safety and duplicate-action prevention. |
| **Analytics and reporting** | Eight charts: sales, repeat rates, customer activity, goal comparison, product sales, stock, worker events and purchasing customers. Six report types: sales, retention, inventory, goal, worker and monthly summary. Date filters, PDF, CSV and A4 print. |
| **SmartDocAI integration** | Shared authentication and workspace switching, existing technical documentation/PDF functionality, explicit store policy import. |
| **Accessible interface** | Lightweight responsive HTML/CSS/JS with English/Hindi controls, loading, empty and error states. |

**Verification boundary:** worker, store and SmartDocAI flows have historical tests. Latest reports, all eight analytics charts and export/browser acceptance, plus persistent account login after restart, remain pending. [Current acceptance matrix →](SUBMISSION.md)

---

## Architecture

```mermaid
flowchart TB
  UI["Frontend · two workspaces"] --> SEC["Session · CSRF · owner authorization"]
  subgraph WORKSPACES["Application workspaces"]
    SD["SmartDocAI<br/>Project & document services"]
    GP["GrowthPilot<br/>Business, goal & history APIs"]
    RC["Report controller<br/>BusinessReports"]
  end
  SEC --> SD
  SEC --> GP
  SEC --> RC
  SD -. explicit policy import .-> GP
  SEC --> CTRL["WorkerController<br/>Start / approve / reject"]
  subgraph WORKER["Autonomous workflow · persisted state"]
    CTRL --> WF["WorkerWorkflow"]
    SCHED["WorkerRunner<br/>Scheduler & retry"] --> WF
    WF --> CTX["WorkerContext<br/>GrowthAnalysisService"]
    CTX --> MEM["WorkerMemory<br/>Relevant previous outcomes"]
    WF --> PL["WorkerPlanner interface"]
    PL --> Q["LocalModelPlanner<br/>Qwen via loopback"]
    PL --> D["ReferencePlanner<br/>Deterministic"]
    Q --> SAFE["Structured choice validation"]
    D --> SAFE
    SAFE --> REVIEW["Human approval checkpoint"]
    REVIEW -->|Owner command| CTRL
    WF --> ACT["Authorized simulation &<br/>receipt outcome measurement"]
  end
  DB[("MySQL<br/>Records · documents · evidence<br/>checkpoints · events")]
  SD --> DB
  GP --> DB
  CTX --> DB
  MEM --> DB
  WF --> DB
  ACT --> DB
  RC --> DB
  RC --> EXP["Charts · PDF · CSV · print"]
  classDef ui fill:#D1FAE5,stroke:#047857,color:#064E3B
  classDef core fill:#DBEAFE,stroke:#1D4ED8,color:#172554
  classDef safe fill:#FEF3C7,stroke:#B45309,color:#78350F
  classDef data fill:#E2E8F0,stroke:#334155,color:#0F172A
  class UI,SD,GP,RC,EXP ui
  class CTRL,WF,SCHED,CTX,MEM,PL,Q,D,ACT core
  class SEC,SAFE,REVIEW safe
  class DB data
```

**Design decision:** one Spring Boot process, a Java scheduler and one MySQL database. The model selects a bounded option; the harness controls execution. Structured entities, policy/evidence documents, relationship projections, sparse lexical product-name vectors and audit history support context and memory without separate graph or vector databases.

## AI Worker

```mermaid
flowchart TD
  P["PENDING"] --> A["ANALYZING<br/>Goal and relevant context"]
  A -->|Eligible opportunity| L["PLANNING<br/>Structured option selection"]
  A -->|No opportunity| N["COMPLETED<br/>No action"]
  L -->|Retryable failure| T["Persist attempt & retry time"]
  T -->|Budget remains| L
  T -->|Limit reached| F["FAILED"]
  L -->|Invalid evidence| F
  L -->|STOP| N
  L -->|Valid choice| H["AWAITING_APPROVAL"]
  H -->|Reject| R["REJECTED"]
  H -->|Approve| V["Revalidate stock, price, consent,<br/>policies and goal"]
  V -->|Changed| F
  V -->|Valid| X["EXECUTING<br/>Recheck and unique action key"]
  X -->|Evidence changed| F
  X -->|Atomic simulated action| M["Measure receipts"]
  M --> C["COMPLETED"]
  C -->|Later receipt / reassess| M
  classDef active fill:#D1FAE5,stroke:#047857,color:#064E3B
  classDef review fill:#FEF3C7,stroke:#B45309,color:#78350F
  classDef failure fill:#FEE2E2,stroke:#B91C1C,color:#7F1D1D
  classDef neutral fill:#E2E8F0,stroke:#334155,color:#0F172A
  class P,A,L,V,X,M,C active
  class H,T review
  class F,R failure
  class N neutral
```

| Engineering principle | Implementation |
|---|---|
| **Context** | Retrieve bounded owner-scoped records; prioritize relevant open enquiries and recent receipt lines. Check consent, price and positive stock observation no older than seven days. Missing or contradictory data carries explicit reasons. |
| **Memory** | Persistent evidence and outcomes; recall up to three relevant previous results by customer/product relationship and sparse lexical similarity. |
| **Permissions** | Planner returns only a supported tool/option/evidence basis or STOP; cannot write arbitrary data or bypass approval. Store text is untrusted evidence. Explicit `BLOCK_FOLLOWUP` veto plus human review. |
| **Recovery** | Durable stage and paused flag, bounded three-attempt budget, persisted retry time and lease. Scheduler resumes due states after restart; approval waits for owner. |
| **Idempotency** | Request key, unique store/customer/goal action key, atomic interaction and checkpoint commit. Rejection suppresses repeated customer proposal for that window. |
| **Outcome** | Reassess recorded receipts, not message counts. No real customer outreach or payment. Merchant initiates subsequent runs. |

[Context and ownership](GROWTHPILOT.md#context-and-ownership) · [Workflow and permissions](GROWTHPILOT.md#handoffs-and-permissions) · [API contract](GROWTHPILOT.md#api)

## Assignment coverage

| Eko requirement | Implemented capability | Technical evidence | Verification / limitation |
|---|---|---|---|
| 1. Business problem & measurable goal | Defined cohorts, goal, threshold, DoD and assumptions | [Goal](GROWTHPILOT.md#business-goal) · [Analysis service](src/main/java/com/akancha/smartdocai/growthworker/GrowthAnalysisService.java) | Historical synthetic pass; real pilot assumptions unvalidated |
| 2. Context engineering | Owner-scoped evidence, freshness, consent, policies, memory | [Context](src/main/java/com/akancha/smartdocai/growthworker/WorkerContext.java) · [Memory](src/main/java/com/akancha/smartdocai/growthworker/WorkerMemory.java) | Historical tests; free-text policy requires review |
| 3. Harness engineering | Tool permission, approval, audits, checkpoints, retries and idempotency | [Workflow](src/main/java/com/akancha/smartdocai/growthworker/WorkerWorkflow.java) · [Runner](src/main/java/com/akancha/smartdocai/growthworker/WorkerRunner.java) · [Restart tests](src/test/java/com/akancha/smartdocai/growthworker/WorkerRestartTests.java) | Historical recovery pass; latest MySQL account restart pending |
| 4. Inference engineering | Provider-independent structured decisions, Qwen and reference comparison | [Local adapter](src/main/java/com/akancha/smartdocai/growthworker/LocalModelPlanner.java) · [Reference](src/main/java/com/akancha/smartdocai/growthworker/ReferencePlanner.java) · [Actual comparison](SUBMISSION.md#latest-live-comparison-qwen25-05b-instruct-q4_k_m-on-cpu) | Genuine workflow passed; quality 0/2 vs 1/2 |
| 5. Multi-model data architecture | Relational, documents/JSON, relationship projection, sparse lexical vectors, events | [Architecture](SUBMISSION.md#architecture) · [Repositories](src/main/java/com/akancha/smartdocai/growthworker/GrowthRepositories.java) | Historical memory tests; no separate graph/vector engine |
| 6. Agent & workflow orchestration | Specialized Java context, planner, validation, execution and outcome roles with durable handoffs | [Worker lifecycle](#ai-worker) · [Workflow](GROWTHPILOT.md#phase-3-worker) | Historical tests; modular workflow, not distributed agents |
| 7. Evaluation & failure handling | Success, rejection, changed-stock, provider failure, recovery and limitations | [Tests](src/test/java/com/akancha/smartdocai/growthworker/WorkerWorkflowTests.java) · [Traces](SUBMISSION.md#evaluation-and-execution-traces) | Earlier measured scenarios; current complete regression pending |

---

## Evaluation

### Local inference vs deterministic planning

| Dimension | Qwen2.5-0.5B-Instruct Q4_K_M | Reference planner |
|---|---|---|
| Approach | Genuine local llama.cpp constrained menu | Deterministic evidence ranking |
| Expected decisions (two synthetic cases) | **0/2** | **1/2** |
| Measured inference latency | 11.935s, 6.922s; approved run 13.086s | Not separately measured |
| Cost | Local CPU/RAM/disk; no paid API | No model server or paid API |
| Privacy | Loopback synthetic evidence | No inference server |
| Observed limitation | Lower-priority source selection; missed free-text policy; earlier malformed output/timeout | Missed arbitrary free-text policy |
| Reliable use | Bounded structured choice with review | Arithmetic, authorization, validation and repeatable baseline |

A separate genuine Qwen run selected option 2, reached approval and recorded exactly one simulated interaction. Earlier invalid decisions and timeout drove the bounded menu and lease changes. **A successful execution is not proof of model quality.** Neither approach should bypass deterministic validation or human policy review.

### Recorded reliability evidence

| Historical case | Observed result | Interaction delta |
|---|---|---:|
| Approve and replay | COMPLETED / AWAIT_NEW_RECEIPTS | 1 |
| Change stock before approval | FAILED / EVIDENCE_CHANGED | 0 |
| Reject | REJECTED / OWNER_REJECTED | 0 |
| Unavailable local provider | FAILED after three attempts | 0 |
| Restart pending approval | Recovered in file-backed H2; executed once | 1 |
| Genuine Qwen approval | Completed once; returning buyers remained 4 | 1 |

| Test evidence | Result |
|---|---|
| Earlier packaged regular regression | **23 passed, 0 failed, 2 skipped** (25 discovered) |
| Latest source | 27 Java tests; latest account-restart and report tests not completed |
| Standalone report renderer | Passed; not a browser/API acceptance test |
| Latest complete Java package, MySQL restart, desktop/mobile reporting/export | Pending; execution environment safety blocker |

[Actual event sequences and evaluation report →](SUBMISSION.md#final-packaged-mysql-execution-traces)

## Technology stack

| Layer | Technologies |
|---|---|
| Backend | Java 21 · Spring Boot 3.5 · Spring MVC · Spring Security · Spring Data JPA |
| Data | MySQL 8 · H2 for isolated tests |
| Frontend | HTML · CSS · vanilla JavaScript |
| Inference | Qwen · llama.cpp · optional Ollama-compatible local adapter · deterministic reference |
| Build and tests | Maven wrapper · JUnit · Spring MockMvc · Node renderer smoke test |
| Reports | OpenPDF · UTF-8 CSV · A4 print CSS |

## Quick start

**Requirements:** Java 21 or compatible newer JDK, MySQL 8, Git, Maven/wrapper. Node is optional for the renderer test. Use an isolated synthetic database and keep credentials out of Git.

> Run Java only in an authorized environment verified safe. The historical development telemetry safety blocker is unresolved; these are setup instructions, not evidence of a new passing build.

**1. Clone and configure**

```powershell
git clone -b feature/autonomous-ai-worker https://github.com/AkanchaRani/SmartDocAI.git
cd SmartDocAI
```

Create an empty MySQL schema (e.g. `smartdocai_demo`) and a scoped local database user through MySQL administration. Set environment variables in PowerShell:

```powershell
$env:SMARTDOC_DB_URL = 'jdbc:mysql://localhost:3306/smartdocai_demo'
$env:SMARTDOC_DB_USER = '<local database user>'
$env:SMARTDOC_DB_PASSWORD = '<local database password>'
$env:GROWTH_MODEL_BACKEND = 'reference'
```

**2. Build, test and start**

```powershell
.\mvnw.cmd package
# Optional independent frontend check:
node src/test/js/reports-render.test.cjs
java -jar target/smartdoc-ai-0.0.1-SNAPSHOT.jar
```

Open [http://localhost:8080/](http://localhost:8080/). Register a synthetic account → choose Autonomous AI Worker → Load sample store → Worker → Start worker → review evidence and approve/reject. Switch back to SmartDocAI without a new login. Standard tests use isolated H2; the two live model tests are opt-in. Reuse the same MySQL configuration after restart; do not use the disposable test database for persistent accounts. The existing local persistent-preview launcher is optional and requires its explicitly imported preview configuration.

**3. Optional genuine local inference**

Obtain a trusted [llama.cpp release](https://github.com/ggml-org/llama.cpp/releases) and official [Qwen2.5-0.5B-Instruct GGUF](https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF) Q4_K_M model. Verify integrity and keep binaries/weights outside the repository.

```powershell
& '<path-to-llama-server.exe>' -m '<path-to-Qwen-GGUF>' --host 127.0.0.1 --port 11434 --ctx-size 2048
```

In the application shell, set the actual model/server name:

```powershell
$env:GROWTH_MODEL_BACKEND = 'llamacpp'
$env:GROWTH_MODEL_NAME = 'qwen2.5-0.5b'
$env:GROWTH_MODEL_PORT = '11434'
$env:GROWTH_MODEL_TIMEOUT_MS = '90000'
java -jar target/smartdoc-ai-0.0.1-SNAPSHOT.jar
```

For explicit live evaluation, with the server running, set `GROWTH_LIVE_EVAL=true` and run `mvn '-Dtest=LivePlannerEvaluationTests,LiveWorkerWorkflowTests' test`. Quality failures are real failures, not reference fallbacks. Clear the flag afterwards. [Environment template](.env.example) · [Inference modes and hardware experiment](GROWTHPILOT.md#inference-modes)

## Documentation hub

| Explore | Technical documentation |
|---|---|
| Architecture and data design | [Architecture and evidence](SUBMISSION.md#architecture) |
| Goal, context and ownership | [Business goal](GROWTHPILOT.md#business-goal) · [Context validation](GROWTHPILOT.md#context-and-ownership) |
| Worker, tools and harness | [Workflow](GROWTHPILOT.md#phase-3-worker) · [Permissions](GROWTHPILOT.md#handoffs-and-permissions) |
| Model experiment and lessons | [Evaluation](GROWTHPILOT.md#final-local-inference-and-memory-update) |
| Execution traces and failure scenarios | [Evidence](SUBMISSION.md#evaluation-and-execution-traces) |
| Engineering decisions | [Engineering notes](GROWTHPILOT.md#engineering-and-evaluation-notes) |
| Reporting API contract | [Reports & analytics](GROWTHPILOT.md#reports--analytics) |
| Security, limits and pending acceptance | [Acceptance review](SUBMISSION.md) |

### Known limitations

Synthetic data only; no proven business impact. One intervention per merchant-started run. Small model quality is limited; arbitrary free-text policies require human interpretation. Inventory is a current observation, not historical ledger. Low connectivity requires online writes. Latest report browser acceptance, persistent MySQL account recovery and the 27-test regression remain pending. The latest execution block must be resolved without bypassing security controls.

---

<div align="center">

**GrowthPilot AI · SmartDocAI**<br>
<sub>Built around evidence, permission and measurable outcomes. Technical prototype for the Eko AI Automation and Software Development internship assignment.</sub>

</div>
