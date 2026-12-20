# Nischal Timsina · Portfolio + AI Projects Playground

One **Spring Boot 4 (Java 21)** app + one **React 19 (Vite, TypeScript)** app.

- `/` : resume homepage (content in `frontend/src/data/resume.ts`)
- `/projects` : AI Projects list (add projects in `frontend/src/data/projects.ts`)
- `/projects/support-agent` : Project 1 write-up + live playground

## Run locally

Prereqs: Java 21, Maven 3.9+, Node 20+.

```bash
# 1. Backend (http://localhost:8080). In-memory H2, seeded on startup.
cd backend
mvn spring-boot:run

# 2. Frontend dev server (http://localhost:5173, proxies /api to :8080)
cd frontend
npm install
npm run dev
```

Single deployable jar (React bundled into Spring Boot's `/static`):

```bash
cd frontend && npm install && npm run build:spring
cd ../backend && mvn package && java -jar target/portfolio-1.0.0.jar   # http://localhost:8080
```

Docker: `docker build -t portfolio . && docker run -p 8080:8080 portfolio`

Tests: `cd backend && mvn test` (RiskEngine unit tests).

### Optional: turn on Claude

The agent runs fully without an LLM (rule-based intent + templates), so the public playground costs nothing.
To let Claude classify messages and polish replies, set an API key before starting the backend:

```bash
export ANTHROPIC_API_KEY=sk-ant-...     # LLM_MODEL defaults to claude-opus-5-5
export LLM_DAILY_CAP=300                # hard cap on calls per day
```

Claude never decides money: refunds come only from `RiskEngine` (plain Java). Low-trust and high-risk replies skip the LLM.

## Project 1: Support Resolution Agent

```
chat -> rate limit -> PII mask -> guardrails -> intent (Claude or rules) -> tool calls (orders, payments,
shipments, refunds) -> policy RAG -> trust score -> root cause | risk engine -> decision & routing ->
actions (refund, ticket, notifications, audit) -> reply        (each step streamed to the UI over SSE)
```

| Package (`backend/.../supportagent`) | What it does |
|---|---|
| `domain` | JPA entities + repositories: customers, orders, payments, shipments, refunds, tickets, notifications, trust events, audit log, chat |
| `agent` | `SupportAgent` orchestrator (the pipeline), prompts |
| `risk` | `RiskEngine`: hard checks, explainable risk signals, decision tiers |
| `trust` | Persistent Customer Trust Score (0–100) with audited events |
| `nlu` | Rule-based intent/entity parser, PII masker, injection guardrails |
| `llm` | Optional Claude client (official Anthropic Java SDK), daily cap |
| `policy` | Policy knowledge base + retrieval |
| `ticketing` | Tickets, notifications, Help Desk (human-in-the-loop) actions |
| `sandbox` | Seed personas, scenarios, `DataService` (all tracked writes) |
| `trace` | Step events, row-level DB change tracker, audit service |
| `web` | REST + SSE controllers |

Key endpoints: `POST /api/p1/chat/stream` (SSE), `POST /api/p1/chat`, `GET /api/p1/tickets`,
`POST /api/p1/tickets/{id}/approve|reject`, `GET /api/p1/notifications`, `GET /api/p1/dashboard`,
`/api/p1/admin/**` (data editing, returns the DB diff), `POST /api/p1/admin/sandbox/reset`.

## Production notes (AWS)

- Postgres: set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` (driver included).
- Container runs on ECS Fargate / App Runner; put the API key in Secrets Manager.
- Rate limiting is in-process per IP; behind a load balancer use API Gateway/WAF or Redis.
- The sandbox is shared by all visitors; reset restores seed data.
