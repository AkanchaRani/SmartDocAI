# 📄 SmartDocAI – Technical Documentation Management System

SmartDocAI is a Spring Boot based web application that helps developers manage software projects and generate technical documentation. It provides a simple dashboard to create projects, manage technical information, generate API documentation, and export project documentation.

---

## 🚀 Features

- User Registration & Login
- Secure Authentication
- Dashboard with Project Statistics
- Project Management (CRUD Operations)
- API Documentation Management
- Database Schema Management
- Technical Information Management
- AI Documentation Generation (Dummy Logic)
- PDF Export Support
- Global Exception Handling
- Input Validation using DTO
- REST APIs
- Responsive User Interface

---

## 🛠️ Technologies Used

### Backend
- Java 21
- Spring Boot
- Spring MVC
- Spring Data JPA
- Hibernate
- Maven

### Frontend
- HTML5
- CSS3
- JavaScript

### Database
- MySQL

### Tools
- IntelliJ IDEA
- Git
- GitHub
- Postman

---

# 🏗️ Project Architecture

```
Controller
     ↓
Service
     ↓
Repository
     ↓
Database
```

The project follows the layered architecture using:

- Controller Layer
- Service Layer
- Repository Layer
- DTO Layer
- Exception Handling Layer
- Entity Layer

---

# 📂 Project Structure

```
SmartDocAI
│
├── src
│   ├── main
│   │   ├── java
│   │   │   ├── controller
│   │   │   ├── dto
│   │   │   ├── entity
│   │   │   ├── exception
│   │   │   ├── repository
│   │   │   ├── service
│   │   │   ├── util
│   │   │   └── image
│   │   │       ├── dashboard.png
│   │   │       ├── login.png
│   │   │       ├── signup.png
│   │   │       ├── project.png
│   │   │       └── generate.png
│   │
│   ├── resources
│   │   ├── static
│   │   └── templates
│
├── pom.xml
└── README.md
```

---

# ⚙️ Modules

## 👤 User Module

- User Registration
- User Login
- Authentication

---

## 📁 Project Module

- Create Project
- Update Project
- Delete Project
- View All Projects

---

## 📘 API Documentation Module

Stores API related information of a software project.

---

## 🗄 Database Schema Module

Stores database table information for documentation.

---

## 💻 Technical Information Module

Stores project technology stack and technical details.

---

## 🤖 Documentation Generation Module

Generates technical documentation automatically using predefined templates.

(Currently implemented using dummy logic. AI integration can be added later.)

---

# 📸 Screenshots

## Registration Page

![Registration](src/main/java/image/signup.png)

---

## Login Page

![Login](src/main/java/image/login.png)

---

## Dashboard

![Dashboard](src/main/java/image/dashboard.png)

---

## Project Management

![Project](src/main/java/image/project.png)

---

## Documentation Generation

![Generate](src/main/java/image/generate.png)

---

# 🗃️ Database

MySQL is used for storing:

- Users
- Projects
- API Details
- Database Schema
- Technical Information
- Generated Documents

---

# 📦 REST APIs

### User APIs

- Register User
- Login User
- Get User
- Update User
- Delete User

### Project APIs

- Create Project
- Get Project
- Update Project
- Delete Project

### API Documentation APIs

CRUD Operations

### Database Schema APIs

CRUD Operations

### Technical Information APIs

CRUD Operations

---

# 🛡 Exception Handling

Global Exception Handler is implemented using:

- @ControllerAdvice
- @ExceptionHandler

Custom exceptions include:

- UserNotFoundException
- ProjectNotFoundException
- InvalidCredentialsException

---

# ✔ Validation

Validation is implemented using:

- @NotBlank
- @Email
- @Size

DTO classes are used to validate user input.

---

# Future Enhancements

- OpenAI Integration
- Gemini API Integration
- JWT Authentication
- Role Based Authentication
- Email Verification
- Swagger/OpenAPI Documentation
- Download Documentation as PDF
- Cloud Deployment
- Docker Support

---

# ▶️ How to Run

### Clone Repository

```bash
git clone https://github.com/AkanchaRani/SmartDocAI.git
```

### Move to Project

```bash
cd SmartDocAI
```

### Configure and run

Use Java 21 or newer and MySQL. Create a database for a fresh install, or use the existing SmartDocAI database to retain its records. Set these variables in PowerShell with your local values. The `.env.example` file lists the supported variables. Spring Boot reads the process environment.

```powershell
$env:SMARTDOC_DB_URL = 'jdbc:mysql://localhost:3306/smartdocai'
$env:SMARTDOC_DB_USER = '<database user>'
$env:SMARTDOC_DB_PASSWORD = '<database password>'
.\mvnw.cmd spring-boot:run
```

Open http://localhost:8080 and sign in to select SmartDocAI or Autonomous AI Worker. Set `SMARTDOC_SECURE_COOKIE=true` for an HTTPS deployment. Run `.\mvnw.cmd test` for tests against a synthetic in-memory database.

For an existing database, back it up securely, rotate any previously committed database credential, and stop all older app instances before starting this version. Hibernate adds the nullable `password_hashed` column. Startup converts legacy passwords to BCrypt in committed batches and preserves IDs, roles, and linked records. Accounts with passwords over BCrypt's byte limit use SHA-256 before BCrypt. Legacy rows without a password require account recovery. If startup is interrupted, restart this version with the same database to resume. Keep any pre-migration backups restricted because they contain plaintext passwords.

Signing in returns no credentials and establishes a server-side session. API clients should fetch `GET /auth/csrf`, retain the session cookie, and send the returned header and token for POST, PUT, and DELETE. Fetch a fresh token after login. User routes are scoped to the signed-in account, and documentation routes are scoped to its projects.

# 👩‍💻 Developer

**Akancha Rani**

MCA Student

Lovely Professional University

GitHub:

https://github.com/AkanchaRani

---

# 📄 License

This project is developed for educational and learning purposes.

---

⭐ If you found this project useful, don't forget to Star this repository.
## GrowthPilot AI (Eko autonomous worker assignment)

SmartDocAI includes a separate grocery growth workspace. A synthetic merchant selects a repeat-purchase goal, loads a reproducible store and starts a worker run. The worker retrieves eligible buyers, grounded enquiries and purchases, checks stock and permission, selects a proposed follow-up, waits for owner approval and records one simulated interaction. Recorded receipts alone determine progress; the demo receipts are synthetic.

### Run locally on Windows

Requirements: Java 21 or compatible newer Java, Maven, MySQL 8 and an isolated empty schema for the synthetic demo. Set these variables in your shell before running the application:

- SMARTDOC_DB_URL, SMARTDOC_DB_USER, SMARTDOC_DB_PASSWORD (see [.env.example](.env.example)).
- GROWTH_MODEL_BACKEND=llamacpp, GROWTH_MODEL_NAME=qwen2.5-0.5b, GROWTH_MODEL_PORT=the local server port, GROWTH_MODEL_TIMEOUT_MS=90000 for the optional local model. Use a CPU llama.cpp server bound to 127.0.0.1 with a verified Qwen2.5-0.5B-Instruct GGUF. The default reference backend is an explicitly labeled deterministic comparison.

Run the normal Maven lifecycle:

```powershell
mvn test
mvn package
java -jar target/smartdoc-ai-0.0.1-SNAPSHOT.jar
```

Open http://localhost:8080, register a synthetic account, choose Autonomous AI Worker, load the sample store and select Worker. Start a run and review the evidence and policies before approving the simulation. You can switch back to SmartDocAI from the same session.

The opt-in live tests require the local inference server and GROWTH_LIVE_EVAL=true. Use -Dtest=LivePlannerEvaluationTests,LiveWorkerWorkflowTests. The regular test suite uses isolated H2 and controlled provider fixtures. See [GrowthPilot implementation and evaluation](GROWTHPILOT.md) and [submission materials](SUBMISSION.md) for the architecture, evidence and limitations.

### Persistent Windows preview (do not switch databases between logins)

The regular application uses the configured `SMARTDOC_DB_URL`, `SMARTDOC_DB_USER` and `SMARTDOC_DB_PASSWORD`. Always use the same MySQL schema. Hibernate is configured with `update`, not `create-drop`. The automated-test profile is intentionally disposable and must never be used for personal preview accounts.

For this Windows checkout, the prior preview instances were isolated synthetic MySQL schemas with generated names and ports. Switching to a different preview did not migrate accounts; a valid password for a user in another database cannot authenticate here.

`Start-LocalPreview.ps1` is a local-only launcher for a persistent copy of the last isolated preview. The first import requires an explicitly selected stopped preview metadata file (for example `target/redesign-final-preview.json`). It copies, rather than replaces, the original database. It stores the copy and Windows-user-encrypted database credentials under the ignored `.local-preview/` directory, outside Maven's `target/`. Once initialized, run:

```powershell
.\Start-LocalPreview.ps1
# To restart only the previously launched application:
.\Start-LocalPreview.ps1 -Restart
```

The fixed preview URL is `http://127.0.0.1:64329/` and the private MySQL port is 64330. The launcher refuses to silently create or replace a database when configuration is missing or inconsistent. Keep the original preview directories intact; accounts originally created on a different historical schema require recovery from that schema rather than another registration. The project's ordinary externally configured MySQL usage remains unchanged.

Verification note: the latest isolated preview data was copied and MySQL recovered on port 64330. Subsequent application launch and the new restart regression execution were interrupted by the execution environment's outbound telemetry safety block; a completed end-to-end result is not yet established.

### Final acceptance and reporting

See [workflow and safeguards](GROWTHPILOT.md) and [architecture, evaluation and acceptance matrix](SUBMISSION.md). The Reports & Analytics view supports six report types and daily/weekly/monthly aggregation. The report preview and PDF/CSV endpoints use the same scoped service; print uses A4 styling. Latest JavaScript renderer smoke test: `node src/test/js/reports-render.test.cjs`.

After the Java execution environment is confirmed safe, run `mvn -o package` with already cached dependencies; this compiles and executes the regular test suite before packaging. The current source contains 27 Java tests (two opt-in model experiments). The last completed suite predates analytics and account-restart tests (23 passed, two skipped). Do not treat the earlier JAR as the updated build. The execution safety block remains unresolved; do not disable controls to run it. Fresh installations can use a separately configured MySQL database; the Windows persistent-preview launcher is only for a previously imported local isolated preview, not required for a fresh clone.

Only source, tests, build configuration, example environment configuration, needed assets and technical documentation are intended for GitHub. Keep generated binaries, models, database copies, actual credentials, logs, video recordings and personal communication drafts outside Git. Review historical credential revocation before publication.
