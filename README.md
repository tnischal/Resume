# Nischal Timsina · Portfolio + AI Projects Playground

One **Spring Boot 4 (Java 21)** app + one **React 19 (Vite, TypeScript)** app.

- `/` : resume homepage (content served by `GET /api/resume` from `backend/src/main/resources/resume/resume.json`)
- `/projects` : AI Projects list (add projects in `frontend/src/data/projects.ts`)
- `/projects/support-agent` : Project 1 write-up + live playground
- `/projects/tartam-sagar` : Project 2 write-up + "Ask the scripture" (RAG)
- `/projects/tartam-sagar/reader` : the Tartam Sagar reader (its own small React app, `frontend/reader.html`)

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

Tests: `cd backend && mvn test` (RiskEngine unit tests + end-to-end sandbox/agent tests).

### Configuration and secrets (`.env`)

Every secret and environment-specific value is an environment variable. For local runs:

```bash
cp .env.example .env      # .env is git-ignored; never commit it
# then fill in OPENAI_API_KEY=sk-... (optional) and any other values
```

Spring Boot loads `.env` automatically from the repo root or `backend/` (`spring.config.import` in
`application.yml`); real environment variables win over the file. With Docker: `docker run --env-file .env -p 8080:8080 portfolio`.
In AWS, put the same keys in Secrets Manager / Parameter Store and inject them as environment variables.

| Variable | Default | Purpose |
|---|---|---|
| `OPENAI_API_KEY` | (empty: rule-based replies) | Turns on the real LLM |
| `OPENAI_MODEL` | `gpt-6-luna` | Cheapest current OpenAI text model ($0.10 in / $0.50 out per 1M tokens) |
| `LLM_DAILY_CAP` | `500` | Hard cap on LLM calls per day |
| `CORS_ORIGINS` | `http://localhost:5173` | Allowed origins when the React dev server runs separately |
| `CHAT_RATE_LIMIT_PER_MINUTE` | `20` | Chat requests per visitor per minute |
| `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` | in-memory H2 | Point at Postgres |
| `COOKIE_SECURE` | `false` | Set `true` when served over https |
| `MONGODB_URI`, `MONGODB_DATABASE` | (empty: Project 2 offline), `skpm` | Scripture database for Project 2 |
| `OPENAI_EMBEDDING_MODEL`, `_DIMENSIONS`, `_PRICE` | `text-embedding-3-small`, `512`, `0.02` | Embeddings for Project 2 |
| `RAG_AUTO_INDEX`, `RAG_COLLECTION` | `true`, `chaupai_embeddings` | Embed new or changed verses on startup, and where vectors are stored |
| `TTS_URL` | (empty: device voices) | Optional Piper server for read-aloud |
| `TRAFFIC_ENABLED`, `TRAFFIC_INTERVAL_MS`, `TRAFFIC_MAX_ORDERS` | `true`, `3500`, `90` | Live store traffic |

For every chat message the backend sends the model the selected customer's full data (orders, payments,
shipments, refunds) plus the deterministic decision, and the model writes the reply from that data only.
The LLM never decides money: refunds come only from `RiskEngine` (plain Java). Low-trust replies use a strict prompt.

## Project 1: Support Resolution Agent

```
chat -> rate limit -> PII mask -> guardrails -> intent (OpenAI or rules) -> tool calls (orders, payments,
shipments, refunds) -> policy RAG -> trust score -> root cause | risk engine -> decision & routing ->
actions (refund, ticket, notifications, audit) -> reply        (each step streamed to the UI over SSE)
```

### Code structure

One Spring Boot app (modular monolith). Each project is its own package with the same layers inside,
so a project could be split into its own service later. Shared code lives in `common`.

```
dev.nischal.portfolio
├── common      exception, config (CORS, rate limit, SPA), llm (OpenAI chat + embeddings, budget, cost), web (SSE), util
├── resume      api · dto · service (+impl) · repo (ResumeRepository) · dao (resume.json on the classpath)
└── project1
    ├── api       thin REST/SSE controllers: Chat, HelpDesk, DataAdmin, Sandbox, Ops, Traffic
    ├── dto       request/ (validated inputs) · response/ (API views) · event/ (domain events)
    ├── service   interfaces, with implementations in */impl
    │   ├── agent     SupportAgentService; pipeline steps (one class per step), diagnosers (one per intent), support helpers
    │   ├── risk      RiskEngine: hard checks, explainable risk signals, decision tiers (the LLM never decides money)
    │   ├── trust     TrustService, TrustRules, TrustScoreListener (reacts to order status events)
    │   ├── ticket    TicketService, HelpDeskService, NotificationService; ticket actions (one class per action)
    │   ├── store     OrderLifecycleService: multi-table writes that must stay consistent
    │   ├── traffic   TrafficService; one generator class per kind of shop event, picked by weight
    │   ├── sandbox   SandboxService, demo data seeder, scenario catalog
    │   ├── admin     StoreAdminService (Data Admin reads/writes, each returns the DB diff)
    │   ├── ops       OpsQueryService (dashboard, notifications, audit, playground meta)
    │   ├── nlu · policy · trace   rule-based NLU, guardrails, PII masking; policy RAG; trace events
    ├── dao       one DAO per table on a shared TrackedDao base (every write is recorded for the DB diff)
    ├── repo      Spring Data JPA repositories
    ├── entity    JPA entities (+ enums/), BaseEntity / TimestampedEntity
    └── config    typed @ConfigurationProperties (LLM, agent, traffic)
```

Design choices: controllers only map HTTP to a service call; services depend on interfaces (DIP);
new behaviour is a new class rather than an edit (pipeline steps, diagnosers, ticket actions, traffic generators
are all Spring-injected lists: open/closed); DAOs own the single "persist and record the change" rule (DRY);
errors are typed exceptions turned into JSON by one `@RestControllerAdvice`.

Key endpoints: `POST /api/p1/chat/stream` (SSE), `POST /api/p1/chat`, `GET /api/p1/tickets`,
`POST /api/p1/tickets/{id}/message|approve|reject`, `GET /api/p1/notifications`, `GET /api/p1/dashboard`,
`GET /api/p1/admin/tables` (sample tables), `/api/p1/admin/**` (add customers/orders/payments/shipments/refunds, returns the DB diff), `POST /api/p1/admin/sandbox/reset`.

### Live store traffic

Ten "Live shopper" customers generate random shop activity in the background (`TrafficService`, one `TrafficEventGenerator` class per event type):
purchases, payments (some declined), label/in-transit/delivered scans, returns, partial credits and refunds.
Every event goes through the same services as manual edits, so Trust Score hooks fire, and each one names
its Kafka topic, producer and consumers. Feed: `GET /api/p1/traffic?after=<id>`, `POST /api/p1/traffic/pause|resume`.
It idles when nobody has the page open. Tune with `TRAFFIC_INTERVAL_MS` and `TRAFFIC_MAX_ORDERS`.

### Help Desk live chat

Help Desk tickets default to **Continue chatting**: `POST /api/p1/tickets/{id}/message` posts to the customer's chat and
keeps the ticket open, and the AI stops replying on that conversation until the ticket is accepted or rejected.

## Project 2: Ask the Scripture (RAG)

The Tartam Sagar reader (books, chapters, three scripts, meanings, keyword search, read-aloud) plus question answering.

```
startup:   verses (MongoDB) -> chunks -> embed new/changed ones -> vectors in chaupai_embeddings + memory
           one chunk per chaupai (verse + meanings), plus chunks for its long explanation when it has one
question:  embed -> cosine similarity over all chunks -> best 10 chaupais, each by its best chunk
           -> LLM reads their verse, meanings and explanation, and answers from those only, with citations
```

```
project2
├── api        Ask (RAG, SSE), Catalog, Content, ReaderSession, Speech; guard/ (bot blocking, same-origin, security headers)
├── dto        reader DTOs · rag/ (question, steps, sources, answer, index status)
├── service    reader (catalog, reading, search) · rag (chunker, indexer, vector index, prompt, ask) · protection · speech
├── dao        MongoDB implementations on MongoGateway (the connection is optional)
├── repo       ChaupaiReadRepository · VerseCorpusRepository · VerseEmbeddingRepository (interfaces)
├── entity     Chaupai, VerseEmbedding (+ enums/)
└── config     typed settings (reader, MongoDB, RAG)
```

- Setup: set `MONGODB_URI` and `OPENAI_API_KEY` in `.env`. The first start embeds every verse in the background (about 33,000 verses,
  8 to 10 million tokens, roughly $0.20); later starts reuse the stored vectors and embed only new or edited verses.
- Vectors are written to their own collection (`RAG_COLLECTION`); verse documents are never modified.
- `VectorIndex` is an exact in-memory search (under 100 MB). Replace the implementation to use Atlas Vector Search or pgvector.
- The reader API returns encrypted chapters and search results and needs a browser session. Ask shows its 10 source verses (verse and location only) as plain text,
  limited per visitor (`CHAT_RATE_LIMIT_PER_MINUTE`) and by `LLM_DAILY_CAP`.
- Endpoints: `POST /api/p2/rag/ask/stream` (SSE), `POST /api/p2/rag/ask`, `GET /api/p2/rag/status`, and the reader's `/api/p2/**`.
- Read-aloud voices: `docker build -t piper piper/`, run it, and set `TTS_URL`. The Hindi voice is licensed for non-commercial use only.

## Production notes (AWS)

- Postgres: set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` (driver included).
- Container runs on ECS Fargate / App Runner; put the API key in Secrets Manager.
- Rate limiting is in-process per IP; behind a load balancer use API Gateway/WAF or Redis.
- The sandbox is shared by all visitors; reset restores seed data.
