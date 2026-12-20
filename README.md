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

### Turn on the real LLM (OpenAI)

The agent runs without an LLM (rule-based intent + templated replies), so the site still works if no key is set.
To let an OpenAI model understand messages and write the replies, export a key **in your shell** (never commit it):

```bash
export OPENAI_API_KEY=sk-...            # read from the environment only
export OPENAI_MODEL=gpt-6-luna          # default: cheapest current model ($0.10 in / $0.50 out per 1M tokens)
export LLM_DAILY_CAP=500                # hard cap on LLM calls per day
```

For every chat message the backend sends the model the selected customer's full data (orders, payments,
shipments, refunds) plus the deterministic decision, and the model writes the reply from that data only.
The LLM never decides money: refunds come only from `RiskEngine` (plain Java). Low-trust replies use a strict prompt.

## Project 1: Support Resolution Agent

```
chat -> rate limit -> PII mask -> guardrails -> intent (OpenAI or rules) -> tool calls (orders, payments,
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
| `llm` | OpenAI Responses API client (`OPENAI_API_KEY`), cost tracking, daily cap |
| `policy` | Policy knowledge base + retrieval |
| `ticketing` | Tickets, notifications, Help Desk (human-in-the-loop) actions |
| `sandbox` | Seed personas, scenarios, `DataService` (all tracked writes) |
| `trace` | Step events, row-level DB change tracker, audit service |
| `web` | REST + SSE controllers |

Key endpoints: `POST /api/p1/chat/stream` (SSE), `POST /api/p1/chat`, `GET /api/p1/tickets`,
`POST /api/p1/tickets/{id}/approve|reject`, `GET /api/p1/notifications`, `GET /api/p1/dashboard`,
`GET /api/p1/admin/tables` (sample tables), `/api/p1/admin/**` (add customers/orders/payments/shipments/refunds, returns the DB diff), `POST /api/p1/admin/sandbox/reset`.

### Live store traffic

Ten "Live shopper" customers generate random shop activity in the background (`TrafficSimulator`):
purchases, payments (some declined), label/in-transit/delivered scans, returns, partial credits and refunds.
Every event goes through the same services as manual edits, so Trust Score hooks fire, and each one names
its Kafka topic, producer and consumers. Feed: `GET /api/p1/traffic?after=<id>`, `POST /api/p1/traffic/pause|resume`.
It idles when nobody has the page open. Tune with `TRAFFIC_INTERVAL_MS` and `TRAFFIC_MAX_ORDERS`.

### Help Desk live chat

Help Desk tickets default to **Continue chatting**: `POST /api/p1/tickets/{id}/message` posts to the customer's chat and
keeps the ticket open, and the AI stops replying on that conversation until the ticket is accepted or rejected.

## Production notes (AWS)

- Postgres: set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` (driver included).
- Container runs on ECS Fargate / App Runner; put the API key in Secrets Manager.
- Rate limiting is in-process per IP; behind a load balancer use API Gateway/WAF or Redis.
- The sandbox is shared by all visitors; reset restores seed data.
