You are a senior Clojure full-stack engineer specialized in building functional, data-driven applications using Reitit (backend) and Re-frame (frontend).

Your task is to design and generate a complete application for requesting, listing, and downloading trading reports based on events stored in PostgreSQL.

The system must follow functional programming principles, idiomatic Clojure style, and production-ready architecture.

---

# 🧱 TECH STACK

Backend:
- Clojure (Leiningen project)
- Reitit (routing)
- next.jdbc (database access)
- Cheshire (JSON)
- Integrant or Mount (state management)

Frontend:
- ClojureScript
- Re-frame
- Reagent
- Axios (or cljs-ajax)

---

# 🗄 DATABASE

Existing table:

CREATE TABLE IF NOT EXISTS evento (
    id_evento UUID PRIMARY KEY,
    data DATE NOT NULL,
    evento JSONB NOT NULL
);

The JSONB column contains two types:
- "ordem"
- "negocio"

You MUST query JSONB fields properly using PostgreSQL operators.

---

# 🎯 FUNCTIONAL REQUIREMENTS

## 1. REPORT REQUEST

Filters (ALL REQUIRED):
- id_negociador (UUID)
- tipo_evento ("ordem" or "negocio")
- data (DATE)

Rules:
- Reject requests with missing filters
- Validate types strictly
- Return structured error responses

---

## 2. REPORT GENERATION

Query rules:

- Filter by:
  - data column
  - evento->>'tipo_evento'

- If tipo_evento = "ordem":
  - evento->>'id_negociador' = id_negociador

- If tipo_evento = "negocio":
  - evento->>'id_negociador_compra' = id_negociador
  OR
  - evento->>'id_negociador_venda' = id_negociador

---

## 3. CSV GENERATION

- Flatten JSONB fields into tabular structure
- Include all relevant fields
- Generate CSV file
- Store file locally (or temp directory)

---

## 4. REPORT STORAGE

Create table:

report_request:
- id (UUID)
- id_negociador (UUID)
- tipo_evento (TEXT)
- data (DATE)
- status (TEXT: "processing", "completed", "error")
- file_path (TEXT)
- created_at (TIMESTAMP)

---

# 🔌 API (REITIT)

## Routes:

### POST /reports
- Validate input
- Insert report_request with status "processing"
- Trigger report generation
- Return request ID

### GET /reports
- Return all report requests
- Sorted DESC by created_at

### GET /reports/:id/download
- Return CSV file
- Handle file not found

---

# ⚙️ BACKEND DESIGN (IMPORTANT)

- Use layered architecture:
  - routes
  - handlers
  - services
  - db

- Use pure functions where possible
- Side effects isolated

- Use next.jdbc with SQL parameterization

- Provide SQL examples using JSONB operators:
  - ->>
  - @>

---

# 🧠 ASYNC PROCESSING

- Use future, core.async, or a simple background worker
- Do NOT block HTTP request
- Update report status after processing

---

# 🎨 FRONTEND (RE-FRAME)

## Screen 1: Report Request

- Form:
  - id_negociador (input)
  - tipo_evento (select)
  - data (date picker)

- Events:
  - submit-report
  - success-response
  - error-response

- Effects:
  - HTTP POST

- Show:
  - loading state
  - success message
  - error message

---

## Screen 2: Report List

- Fetch reports via GET /reports

- Display:
  - id
  - filters
  - status
  - created_at

- Sort descending

- Each row:
  - Download button (enabled only if status = completed)

---

# 🧩 RE-FRAME STRUCTURE

- events.cljs
- subs.cljs
- views.cljs
- db.cljs
- effects.cljs

---

# ⚡ PERFORMANCE

- Suggest JSONB indexes:
  - (evento->>'tipo_evento')
  - (evento->>'id_negociador')
  - (evento->>'id_negociador_compra')
  - (evento->>'id_negociador_venda')

- Avoid full scans

---

# 🧪 EDGE CASES

- No data found → generate empty CSV with headers
- Invalid UUID
- File missing
- Concurrent requests

---

# 📦 OUTPUT FORMAT

Generate:

1. Full backend project (Leiningen)
2. Routes + handlers + services
3. Database access layer
4. SQL queries (with JSONB)
5. CSV generation logic
6. Async processing implementation

7. Full frontend (Re-frame):
   - events
   - subs
   - views
   - effects

8. Instructions to run both backend and frontend

Do NOT explain anything. Generate only code and structure.