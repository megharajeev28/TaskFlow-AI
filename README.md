# TaskFlow AI – Concurrent Job Scheduling & Execution Platform

A full-stack asynchronous job execution and monitoring platform built with **Java, Spring Boot, React, and Python**. TaskFlow enables job submission, concurrent execution, worker coordination, automatic retry handling, failure tracking, and documentation-based assistance through a RAG-inspired service.

The project explores core backend engineering concepts including concurrency, asynchronous processing, task lifecycle management, fault handling, REST API development, database persistence, and service integration.

---

## Overview

TaskFlow provides a centralized interface to submit jobs, monitor their execution, inspect worker activity, and investigate execution failures.

The platform consists of three main components:

- **TaskFlow API:** Java Spring Boot backend responsible for job management, database persistence, asynchronous execution, and retry scheduling.
- **TaskFlow Dashboard:** React frontend for job submission, execution monitoring, and decision-log inspection.
- **TaskFlow AI Assistant:** Python FastAPI service integrated with ChromaDB for semantic documentation retrieval and rule-based job failure analysis.

## Key Features

### 1. Asynchronous Job Execution

- Submit jobs through REST APIs without waiting for execution to finish.
- Execute jobs asynchronously using a fixed-size thread pool.
- Support concurrent job processing using three worker threads.
- Track worker assignments and job execution states.

### 2. Job Lifecycle Management

- Manage job states including `PENDING`, `RUNNING`, `COMPLETED`, and `DEAD_LETTER`.
- Maintain job metadata, retry counts, maximum retry limits, and creation timestamps.
- Record timestamped execution events for monitoring and debugging.

### 3. Automatic Retry Mechanism

- Automatically retry failed jobs up to a configurable retry limit.
- Implement exponential-backoff scheduling using `ScheduledExecutorService`.
- Increase retry delays exponentially between consecutive attempts.
- Resubmit eligible jobs to the worker pool after the scheduled delay.

**Retry strategy:**

The delay is calculated using:

\[
\text{Delay} = 400 \times 2^{(n-1)} \text{ ms}
\]

where \(n\) represents the retry number.

| Retry number | Backoff delay |
|---|---:|
| 1 | 400 ms |
| 2 | 800 ms |
| 3 | 1600 ms |

The configured `maxRetries` determines the number of retries allowed after the initial execution. For example, `maxRetries: 2` allows one initial attempt and up to two additional attempts.

### 4. Dead-Letter Handling

- Transition jobs to `DEAD_LETTER` after exhausting their retry allowance.
- Preserve execution history for inspection.
- Distinguish successful execution from jobs that exhaust their retries.

### 5. Execution Decision Logs

- Record job creation events.
- Track worker assignments and execution attempts.
- Log failures, retry decisions, backoff intervals, and final states.
- Expose job-level execution history through the API.

### 6. AI-Assisted Documentation & Failure Analysis

- Index project documentation using ChromaDB.
- Retrieve relevant documentation sections through semantic search.
- Analyze execution logs using rule-based failure summaries.
- Provide a separate FastAPI endpoint for documentation queries and job-context analysis.

The current implementation focuses on semantic retrieval and rule-based analysis rather than LLM-generated failure explanations.

### 7. Monitoring Dashboard

- Submit new jobs through an interactive React interface.
- Monitor execution status through automatic polling.
- Configure job priority labels and retry limits.
- Simulate job failures to test retry handling.
- Inspect timestamped execution logs.
- Query the TaskFlow AI Assistant for documentation and failure-related explanations.

**V1 scheduling note:** Priority labels are accepted and stored as job metadata, but they do not currently determine execution order. Priority-aware scheduling is planned for V2.

---

## System Architecture

<img width="800" alt="TaskFlow AI V1 System Architecture" src="https://github.com/user-attachments/assets/e4284cb3-ac61-45d2-a519-a5a150c70ad8" />

*Figure 1. TaskFlow AI V1 – Architecture of the asynchronous job execution, retry management, monitoring, and documentation retrieval system.*

### Job Execution Flow

1. A user submits a job through the React dashboard.
2. The Spring Boot controller receives the job request.
3. The `JobService` creates and persists the job using Spring Data JPA.
4. The job is submitted to the asynchronous worker pool.
5. A worker picks up the job and updates its status to `RUNNING`.
6. On successful execution, the job transitions to `COMPLETED`.
7. On failure, the retry handler calculates an exponential-backoff delay.
8. If retries remain, the job returns to `PENDING` and is scheduled for another execution.
9. If the retry limit is exhausted, the job transitions to `DEAD_LETTER`.

---

## Technology Stack

| Component | Technologies |
|---|---|
| Backend | Java, Spring Boot |
| Concurrency | ExecutorService, ScheduledExecutorService |
| Database | H2, Spring Data JPA |
| Frontend | React, Vite, Tailwind CSS |
| AI Service | Python, FastAPI |
| Vector Database | ChromaDB |
| API Communication | REST, JSON |
| Build Tool | Maven |

---

## Project Structure

```text
TaskFlow/
│
├── docs/
│
├── taskflow-api/
│   └── taskflow-api/
│       ├── pom.xml
│       ├── mvnw
│       └── src/
│           └── main/
│               └── java/
│                   └── com/taskflow/taskflow_api/
│                       ├── controller/
│                       │   └── JobController.java
│                       ├── entity/
│                       │   └── JobEntity.java
│                       ├── repository/
│                       │   └── JobRepository.java
│                       └── service/
│                           └── JobService.java
│
├── taskflow-backend/
│   └── src/
│       └── main/java/com/taskflow/
│           ├── dispatcher/
│           ├── model/
│           ├── scheduler/
│           ├── worker/
│           └── Main.java
│
├── taskflow-frontend/
│   ├── src/
│   │   ├── App.jsx
│   │   └── index.css
│   ├── package.json
│   └── vite.config.js
│
├── taskflow-rag/
│   ├── app/
│   │   └── main.py
│   ├── knowledge_base/
│   │   └── taskflow_docs.md
│   ├── chroma_db/
│   └── requirements.txt
│
└── README.md
```

**Note:** The standalone `taskflow-backend` module is retained in the repository. The Spring Boot application under `taskflow-api/taskflow-api` is the API backend used in the current run instructions.

---

## Getting Started

### Prerequisites

Install the following:

- Java version compatible with the project configuration in `pom.xml`.
- Maven, or use the included Maven wrapper.
- Python 3.10+.
- Node.js and npm.

### 1. Clone the Repository

```bash
git clone <YOUR_GITHUB_REPOSITORY_URL>
cd TaskFlow
```

### 2. Start the Spring Boot Backend

Open a terminal:

```powershell
cd taskflow-api/taskflow-api
.\mvnw.cmd spring-boot:run
```

Backend:

`http://localhost:8080`

### 3. Start the Python AI Assistant

Open another terminal:

```powershell
cd taskflow-rag
python -m venv venv
.\venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000
```

AI Assistant:

`http://localhost:8000`

API documentation:

`http://localhost:8000/docs`

### 4. Start the React Frontend

Open another terminal:

```bash
cd taskflow-frontend
npm install
npm run dev
```

Dashboard:

`http://localhost:5173`

---

## REST API Reference

### Spring Boot API

Base URL:

`http://localhost:8080/api/jobs`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/jobs` | Submit a new job |
| GET | `/api/jobs` | Retrieve all jobs |
| GET | `/api/jobs/{id}` | Retrieve a specific job |

### Submit a Job

**Request:**

```json
{
  "name": "Report-Generation",
  "taskType": "REPORT",
  "priority": "CRITICAL",
  "maxRetries": 2,
  "simulateFailure": false
}
```

**PowerShell:**

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/jobs" `
  -Method POST `
  -ContentType "application/json" `
  -Body '{"name":"Report-Generation","taskType":"REPORT","priority":"CRITICAL","maxRetries":2,"simulateFailure":false}'
```

### Retrieve All Jobs

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/jobs"
```

### Retrieve a Specific Job

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/jobs/1"
```

### FastAPI AI Assistant

| Method | Endpoint | Description |
|---|---|---|
| GET | `/health` | Check service health and indexed documentation |
| POST | `/ask` | Retrieve documentation and analyze job context |

**Example request:**

```json
{
  "question": "How does exponential backoff work?",
  "job_context": null
}
```

---

## Failure Simulation & Retry Testing

TaskFlow supports controlled failure simulation to demonstrate its retry mechanism.

1. Start the Spring Boot backend, Python AI Assistant, and React frontend.
2. Open the dashboard.
3. Submit a job with `simulateFailure` enabled.
4. Configure `maxRetries` to `2`.
5. Observe the job transition through its execution attempts.
6. Inspect the timestamped decision log.
7. Verify that the job reaches `DEAD_LETTER` after exhausting its retries.
8. Use the AI Assistant to retrieve relevant documentation and analyze the job context.

---

## Engineering Concepts Demonstrated

- Concurrent programming and thread pools.
- Asynchronous job processing.
- RESTful API design.
- Database persistence and ORM.
- Exponential-backoff retry strategies.
- Job lifecycle management.
- Fault handling and dead-letter processing.
- Vector search and semantic retrieval.
- Frontend-backend service integration.
- Execution logging and debugging.

---

## Roadmap – TaskFlow V2

The following improvements are planned and are not part of the current V1 implementation:

- [ ] Priority-based scheduling using `PriorityBlockingQueue`.
- [ ] FIFO ordering among jobs with equal priority.
- [ ] Dedicated worker-consumer loops.
- [ ] Thread-safe job claiming and execution.
- [ ] Improved job lifecycle modelling using Java enums.
- [ ] Structured execution logs.
- [ ] Input validation and centralized exception handling.
- [ ] PostgreSQL persistence.
- [ ] Independent worker processes and message-broker integration.
- [ ] Docker-based service deployment.
- [ ] Automated unit and integration testing.
- [ ] LLM-powered grounded failure explanations with source references.

---

## Project Goal

TaskFlow is an exploration of backend systems engineering, focusing on how asynchronous workloads can be submitted, executed, monitored, and recovered from failures.

The long-term objective is to evolve the prototype into a reliable distributed task execution platform with priority-aware scheduling, independently scalable workers, and intelligent execution observability.

**Built with Java, Spring Boot, React, Python, FastAPI, and ChromaDB.**
