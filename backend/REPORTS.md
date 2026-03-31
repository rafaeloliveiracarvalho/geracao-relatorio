# Trading Report System

## Running the Project

### 1. Database Setup
Ensure you have the PostgreSQL container running:
```bash
docker compose up -d
```

Run the following SQL to create the necessary table and indexes:
```sql
CREATE TABLE IF NOT EXISTS report_request (
    id UUID PRIMARY KEY,
    id_negociador UUID NOT NULL,
    tipo_evento TEXT NOT NULL,
    data DATE NOT NULL,
    status TEXT NOT NULL,
    file_path TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_evento_tipo ON evento ((evento->>'tipo_evento'));
CREATE INDEX idx_evento_negociador ON evento ((evento->>'id_negociador')) WHERE (evento->>'tipo_evento' = 'ordem');
CREATE INDEX idx_evento_negociador_compra ON evento ((evento->>'id_negociador_compra')) WHERE (evento->>'tipo_evento' = 'negocio');
CREATE INDEX idx_evento_negociador_venda ON evento ((evento->>'id_negociador_venda')) WHERE (evento->>'tipo_evento' = 'negocio');
```

### 2. Backend
Navigate to the backend directory and start the server:
```bash
cd backend
lein run
```
The API will be available at `http://localhost:3000`.

### 3. Frontend
Navigate to the frontend directory and start the UI:
```bash
cd frontend
npx shadow-cljs watch app
```
Or if you prefer using leiningen (ensure you have the plugin configured):
```bash
lein figwheel
```
Access the application at `http://localhost:8082`.

## Docker
Alternatively, run everything from the root using Docker:
```bash
docker compose up --build -d
```

## Features
- Request reports by Negotiator UUID, Type (Ordem/Negocio), and Date.
- Asynchronous report generation to CSV.
- Download generated reports from the history list.
- Real-time status updates (Processing -> Completed/Error).
