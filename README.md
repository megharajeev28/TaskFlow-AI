# TaskFlow AI

A full-stack distributed task scheduling platform with priority execution, multi-worker pooling, exponential-backoff retries, dead-letter handling, and a decoupled RAG assistant for documentation Q&A and failure log analysis.

## Features

- **Priority & FIFO Scheduling**: Supports `CRITICAL`, `HIGH`, `NORMAL`, and `LOW` priorities with FIFO tie-breaking.
- **Asynchronous Worker Pool**: Three simulated workers (`worker-1`, `worker-2`, `worker-3`) claim and execute jobs concurrently with round-robin handoff.
- **Exponential-Backoff Retries**: Failed jobs automatically reschedule with `2^(attempt - 1) * 400ms` backoff (`400ms` → `800ms` → `1600ms`).
- **Dead-Letter Queue (`DEAD_LETTER`)**: Jobs that exhaust `maxRetries` transition cleanly to `DEAD_LETTER` for auditing.
- **Timestamped Decision Logs**: Every job records creation, worker claims, failures, backoff intervals, and final state transitions.
- **Live React Dashboard**: Dark-themed UI with 2-second auto-polling, job submission, failure simulation toggle, and a Decision Log inspector.
- **Decoupled RAG Assistant**: Local FastAPI + ChromaDB microservice for semantic documentation Q&A and automated job failure log summaries.

## Architecture

| Service | Tech Stack | Port | Description |
| :--- | :--- | :--- | :--- |
| **`taskflow-api`** | Java, Spring Boot, H2 Database | `8080` | REST API, H2 persistence, async worker pool, retry scheduler, and `decisionLog` recording |
| **`taskflow-rag`** | Python, FastAPI, ChromaDB | `8000` | Local vector database indexing `taskflow_docs.md`, semantic Q&A, and failure log summarization |
| **`taskflow-frontend`** | React, Vite, Tailwind CSS | `5173` | Live monitoring dashboard, job submission form, log modal, and RAG Assistant panel |

## Project Structure

```text
TaskFlow/
├── README.md
├── taskflow-api/
│   └── taskflow-api/
│       ├── pom.xml
│       ├── mvnw.cmd
│       └── src/main/java/com/taskflow/taskflow_api/
│           ├── TaskflowApiApplication.java
│           ├── controller/JobController.java
│           ├── entity/JobEntity.java
│           ├── repository/JobRepository.java
│           └── service/JobService.java
├── taskflow-rag/
│   ├── app/main.py
│   ├── chroma_db/
│   └── knowledge_base/taskflow_docs.md
└── taskflow-frontend/
    ├── package.json
    ├── vite.config.js
    └── src/
        ├── index.css
        └── App.jsx
```

## Running Locally

Start each service in its own PowerShell terminal from the `TaskFlow` root directory.

### 1. Spring Boot Backend (`:8080`)
```powershell
cd "C:\Users\Megha Rajeev\OneDrive\Desktop\TaskFlow\taskflow-api\taskflow-api"
.\mvnw.cmd spring-boot:run
```
Wait until you see `Started TaskflowApiApplication` in the terminal.

### 2. Python FastAPI RAG Service (`:8000`)
```powershell
cd "C:\Users\Megha Rajeev\OneDrive\Desktop\TaskFlow\taskflow-rag"
.\venv\Scripts\Activate.ps1
uvicorn app.main:app --reload --port 8000
```
Wait until you see `Uvicorn running on http://127.0.0.1:8000`.

### 3. React + Vite Frontend (`:5173`)
```powershell
cd "C:\Users\Megha Rajeev\OneDrive\Desktop\TaskFlow\taskflow-frontend"
npm run dev
```
Open **`http://localhost:5173`** in your browser.

## API Endpoints

| Service | Method | Endpoint | Description |
| :--- | :--- | :--- | :--- |
| **Spring Boot** | `POST` | `/api/jobs` | Enqueue a job (`name`, `taskType`, `priority`, `maxRetries`, `simulateFailure`) |
| **Spring Boot** | `GET` | `/api/jobs` | List all jobs with live status, assigned worker, and decision logs |
| **Spring Boot** | `GET` | `/api/jobs/{id}` | Fetch a single job by ID |
| **FastAPI RAG** | `GET` | `/health` | Check RAG service status and indexed markdown section count |
| **FastAPI RAG** | `POST` | `/ask` | Query documentation (`question`) and optionally summarize a job log (`job_context`) |

### Quick PowerShell API Tests

Submit a normal job:
```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/jobs" -Method Post -ContentType "application/json" `
  -Body '{"name":"Report-Gen","taskType":"REPORT","priority":"CRITICAL","maxRetries":2,"simulateFailure":false}'
```

Fetch all jobs:
```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/jobs"
```

Query the RAG assistant:
```powershell
Invoke-RestMethod -Uri "http://localhost:8000/ask" -Method Post -ContentType "application/json" `
  -Body '{"question":"How does exponential backoff work?"}'
```

## Testing Failure Retries & AI Log Analysis

1. Open **`http://localhost:5173`**.
2. In the **Submit New Job** form, enter a job name (e.g., `Fail-Test`), set **Max Retries** to `2`, and check **Simulate failure**.
3. Click **Enqueue Job** and watch the job cycle `RUNNING → PENDING → RUNNING → PENDING → DEAD_LETTER` across `worker-1`, `worker-2`, and `worker-3` with `400ms` and `800ms` backoff.
4. Click **Inspect** on the job row to view the timestamped `decisionLog`, then click **Explain with AI** to send the failure log directly to the **TaskFlow RAG Assistant**.
