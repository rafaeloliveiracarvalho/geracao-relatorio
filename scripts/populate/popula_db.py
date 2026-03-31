import uuid
import json
import random
from datetime import datetime, timedelta
import psycopg2
from psycopg2.extras import execute_values

# --- CONFIGURATION (PARAMETERIZATION) ---
NUM_ORDENS_COMPRA_CANCELADAS = 5
NUM_ORDENS_VENDA_CANCELADAS = 5
NUM_MATCHINGS = 20  # Each generates 2 orders (1 buy, 1 sell) + 1 business event
START_DATE = datetime(2026, 3, 1)
SYMBOLS = ["PETR4", "VALE3", "ITUB4", "BBDC4", "ABEV3"]
PRICE_BASE = {
    "PETR4": 35.50,
    "VALE3": 68.20,
    "ITUB4": 32.10,
    "BBDC4": 14.50,
    "ABEV3": 12.80
}

# NEGOTIATORS
UUID_NEGOCIADOR_1 = "d0a1b2c3-d4e5-4f6a-8b9c-0d1e2f3a4b5c"
UUID_NEGOCIADOR_2 = "a1b2c3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d"

# DATABASE CONNECTION
DB_CONFIG = {
    "dbname": "postgres",
    "user": "postgres",
    "password": "password",
    "host": "localhost",
    "port": "5432"
}

def generate_uuid():
    return str(uuid.uuid4())

def get_random_timestamp(current_time):
    # Progress time between 1 and 30 seconds
    return current_time + timedelta(seconds=random.randint(1, 30))

def create_order_event(id_ordem, negociador, simbolo, parte, qtde, preco, status, timestamp, negocios=None):
    id_evento = generate_uuid()
    event_data = {
        "id_evento": id_evento,
        "id_ordem": id_ordem,
        "ts_evento": timestamp.isoformat(),
        "id_negociador": negociador,
        "simbolo": simbolo,
        "parte": parte,
        "qtde": qtde,
        "preco": float(preco),
        "status": status,
        "negocios": negocios if negocios else [],
        "tipo_evento": "ordem"
    }
    return (id_evento, timestamp.date(), json.dumps(event_data))

def create_business_event(id_negocio, id_negociador_compra, id_negociador_venda, simbolo, qtde, preco, timestamp):
    id_evento = generate_uuid()
    event_data = {
        "id_evento": id_evento,
        "id_negocio": id_negocio,
        "ts_evento": timestamp.isoformat(),
        "id_negociador_compra": id_negociador_compra,
        "id_negociador_venda": id_negociador_venda,
        "status": "pendente-liquidacao",
        "simbolo": simbolo,
        "qtde": qtde,
        "preco": float(preco),
        "tipo_evento": "negocio"
    }
    return (id_evento, timestamp.date(), json.dumps(event_data))

def generate_all_events():
    events = []
    current_time = START_DATE
    
    # 1. Generate Cancelled Buy Orders
    for _ in range(NUM_ORDENS_COMPRA_CANCELADAS):
        current_time = get_random_timestamp(current_time)
        simbolo = random.choice(SYMBOLS)
        preco = round(PRICE_BASE[simbolo] * (1 + random.uniform(-0.02, 0.02)), 2)
        events.append(create_order_event(
            generate_uuid(), UUID_NEGOCIADOR_1, simbolo, "compra", 
            random.randint(1, 10) * 100, preco, "cancelada", current_time
        ))

    # 2. Generate Cancelled Sell Orders
    for _ in range(NUM_ORDENS_VENDA_CANCELADAS):
        current_time = get_random_timestamp(current_time)
        simbolo = random.choice(SYMBOLS)
        preco = round(PRICE_BASE[simbolo] * (1 + random.uniform(-0.02, 0.02)), 2)
        events.append(create_order_event(
            generate_uuid(), UUID_NEGOCIADOR_2, simbolo, "venda", 
            random.randint(1, 10) * 100, preco, "cancelada", current_time
        ))

    # 3. Generate Matchings
    for _ in range(NUM_MATCHINGS):
        simbolo = random.choice(SYMBOLS)
        qtde = random.randint(1, 10) * 100
        preco = round(PRICE_BASE[simbolo] * (1 + random.uniform(-0.01, 0.01)), 2)
        
        id_negocio = generate_uuid()
        
        # Decide who buys and who sells
        if random.choice([True, False]):
            comprador, vendedor = UUID_NEGOCIADOR_1, UUID_NEGOCIADOR_2
        else:
            comprador, vendedor = UUID_NEGOCIADOR_2, UUID_NEGOCIADOR_1
            
        # Order Buy
        current_time = get_random_timestamp(current_time)
        id_ordem_compra = generate_uuid()
        events.append(create_order_event(
            id_ordem_compra, comprador, simbolo, "compra", 
            qtde, preco, "finalizada", current_time, [id_negocio]
        ))
        
        # Order Sell
        current_time = get_random_timestamp(current_time)
        id_ordem_venda = generate_uuid()
        events.append(create_order_event(
            id_ordem_venda, vendedor, simbolo, "venda", 
            qtde, preco, "finalizada", current_time, [id_negocio]
        ))
        
        # Business Event
        current_time = get_random_timestamp(current_time)
        events.append(create_business_event(
            id_negocio, comprador, vendedor, simbolo, qtde, preco, current_time
        ))

    # Sort events by timestamp to ensure chronological progression in the list
    events.sort(key=lambda x: json.loads(x[2])['ts_evento'])
    
    return events

def insert_into_db(events):
    conn = None
    cur = None
    try:
        conn = psycopg2.connect(**DB_CONFIG)
        cur = conn.cursor()
        
        # Ensure table exists
        cur.execute("""
            CREATE TABLE IF NOT EXISTS evento (
                id_evento UUID PRIMARY KEY,
                data DATE NOT NULL,
                evento JSONB NOT NULL
            );
        """)
        
        # Batch insert
        query = "INSERT INTO evento (id_evento, data, evento) VALUES %s"
        execute_values(cur, query, events)
        
        conn.commit()
        print(f"Successfully inserted {len(events)} events into the database.")
        
    except Exception as e:
        print(f"Error connecting to or inserting into database: {e}")
        if conn:
            conn.rollback()
    finally:
        if cur:
            cur.close()
        if conn:
            conn.close()

if __name__ == "__main__":
    all_events = generate_all_events()
    insert_into_db(all_events)
