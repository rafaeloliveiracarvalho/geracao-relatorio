# Relatório de Dados PG

API para geração de relatórios de negociação em formato CSV.

## Stack

- **Backend:** Clojure + Ring + Reitit
- **Frontend:** ClojureScript + re-frame
- **Banco de Dados:** PostgreSQL
- **Armazenamento:** AWS S3 (LocalStack em desenvolvimento)
- **Container:** Docker + Docker Compose

## Funcionalidades

- Criar requisição de relatório de negociações
- Listar todas as requisições de relatórios
- Download de relatórios gerados em CSV
- Processamento assíncrono de relatórios

## Configuração

### Variáveis de Ambiente

| Variável | Descrição | Padrão |
|----------|-----------|--------|
| DB_HOST | Host do PostgreSQL | localhost |
| DB_PORT | Porta do PostgreSQL | 5432 |
| DB_NAME | Nome do banco | postgres |
| DB_USER | Usuário do banco | postgres |
| DB_PASSWORD | Senha do banco | password |
| AWS_ENDPOINT | Endpoint do S3 | http://localhost:4566 |
| AWS_REGION | Região AWS | us-east-1 |
| AWS_ACCESS_KEY_ID | Chave de acesso AWS | test |
| AWS_SECRET_ACCESS_KEY | Chave secreta AWS | test |
| S3_BUCKET_NAME | Nome do bucket S3 | relatorio |

## Executando

```bash
docker-compose up --build
```

A aplicação estará disponível em:
- Frontend: http://localhost:8082
- Backend API: http://localhost:3000

## API Endpoints

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | /api/reports | Criar requisição de relatório |
| GET | /api/reports | Listar todos os relatórios |
| GET | /api/reports/:id/download | Download do relatório |

## Exemplo de Uso

### Criar Relatório

```bash
curl -X POST http://localhost:3000/api/reports \
  -H "Content-Type: application/json" \
  -d '{"id_negociador": "123", "tipo_evento": "negocio", "data": "2026-03-31"}'
```

### Listar Relatórios

```bash
curl http://localhost:3000/api/reports
```

### Baixar Relatório

Acesse via interface web ou:
```bash
curl -o report.csv http://localhost:3000/api/reports/{id}/download
```

## Logs

Os logs do backend podem ser visualizados com:

```bash
docker-compose logs -f backend
```

## Desenvolvimento

### Estrutura do Projeto

```
relatorio-dados-pg/
├── backend/          # API Clojure
│   ├── src/
│   │   └── backend/
│   │       ├── core.clj      # Ponto de entrada
│   │       ├── handler.clj  # Handlers HTTP
│   │       ├── service.clj  # Lógica de negócio
│   │       ├── db.clj       # Operações PostgreSQL
│   │       ├── s3.clj      # Integração S3
│   │       └── routes.clj  # Definição de rotas
│   └── project.clj   # Dependências Leiningen
├── frontend/         # Frontend ClojureScript
│   └── src/
│       └── frontend/
│           ├── core.cljs
│           ├── events.cljs
│           ├── effects.cljs
│           ├── views.cljs
│           └── subs.cljs
└── docker-compose.yml
```

### Endpoints Disponíveis

- `POST /api/reports` - Cria relatório
- `GET /api/reports` - Lista relatórios
- `GET /api/reports/:id/download` - Baixa CSV
