Quero um prompt para construir uma aplicação para solicitação, listagem e download de relatórios de ordems ou negócios.

- Filtros do relatório
  - Negociador -> id_negociador
  - Tipo -> ordem | negocio
  - data -> 2026-03-27
  * TODOS OS FILTROS SÃO OBRIGATÓRIOS

- Frontend
  - Linguagem e programação -> ClojureScript + Refreame
  - Telas
    - Solicitação de relatório
      - Onde são estabelecidos os filtros para solicitação
      - Feedback visual de sucesso ou erro na solicitação
    - Listagem/Download dos relatórios solicitados
      - Listagem decrescente por data (mais recente para mais antigo) das solicitações
      - Botão de download em cada solicitação

- API
  - Linguagem e programação -> Clojure (leiningen) + Reitit
  - Rotas
    - Solicitação de relatório
    - Listagem de relatórios solicitados
    - Download de relatórios solicitados

- PostgreSQL
  - Tabela "evento"
      - Possui eventos de dois tipos: 
          - ordem 
          - negócio
      - Ela possui três colunas: 
          - id_evento (UUID) - Mesmo valor do id_evento do JSON da coluna evento
          - data      (Date) - Mesma da 
          - evento    (JSON)

      ```sql
      CREATE TABLE IF NOT EXISTS evento (
                id_evento UUID PRIMARY KEY,
                data DATE NOT NULL,
                evento JSONB NOT NULL
            );
      ```

      - Os JSONs da coluna evento possuem os seguintes dados:
          - Evento de Ordem
          ```json
          {
              "id_evento": "UUid",
              "id_ordem": "UUid",
              "ts_evento": "timestamp",
              "id_negociador": "UUid", // identificador do negociador (pessoa ou instituição)
              "simbolo": "string", // símbolo do ativo negociado
              "parte": "string", // "compra" ou "venda"
              "qtde": 1, // quantidade negociada
              "preco": 1.0, // preço negociado
              "status": "string", // "pendente-matching", "finalizada" ou "cancelada"
              "negocios": [
                  "uuid"
              ],
              "tipo_evento": "string" // "ordem" ou "negocio"
          }
          ```
          - Evento de Negócio
          ```json
          {
              "id_evento": "UUid",
              "id_negocio": "UUid",
              "ts_evento": "timestamp",
              "id_negociador_compra": "UUid", // identificador do negociador (pessoa ou instituição) (mesmo que id_negociador da ordem de compra)
              "id_negociador_venda": "UUid", // identificador do negociador (pessoa ou instituição) (mesmo que id_negociador da ordem de venda)
              "status": "string", // "pendente-liquidacao", "finalizado" ou "cancelado"

              "simbolo": "string", // símbolo do ativo negociado
              "qtde": 1, // quantidade negociada
              "preco": 1.0, // preço negociado
              "tipo_evento": "string" // "ordem" ou "negocio"
          }
          ```
      - Relação entre Ordens e Negócios
          - O status inicial de uma ordem é "pendente-matching"
          - Sempre que existirem duas ordens de partes opostas (uma compra e outra venda), com mesmos ativo, preco e quantidade, podemos dizer que "deram matching". Então o status das duas ordem passa para "finalizada"
          - Quando duas ordem dão matching é gerado um negócio com status "pendente-liquidacao" e a chave negócios dos eventos de ordem (compra e venda) é preenchida com um vetor contendo o id do negócio.