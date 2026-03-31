import uuid
import json
import random
from datetime import datetime, timedelta
from decimal import Decimal
import psycopg2
from psycopg2.extras import execute_values
import argparse

# --- CONFIGURATION ---
DB_CONFIG = {
    "host": "localhost",
    "database": "postgres",
    "user": "postgres",
    "password": "password"
}

# Simulation Parameters
START_DATE = datetime(2023, 10, 27, 9, 0, 0)
SYMBOLS = ["AAPL", "TSLA", "BTCUSDT", "ETHUSD"]

# Negotiator Constants
UUID_NEGOCIADOR_1 = "550e8400-e29b-41d4-a716-446655440000"
UUID_NEGOCIADOR_2 = "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11"

class MarketSimulator:
    def __init__(self, num_matchings=50, num_cancelled_buy=15, num_cancelled_sell=15, num_pending_matching=10):
        self.num_matchings = num_matchings
        self.num_cancelled_buy = num_cancelled_buy
        self.num_cancelled_sell = num_cancelled_sell
        self.num_pending_matching = num_pending_matching
        self.events = []
        self.current_ts = START_DATE
        self.price_map = {symbol: round(random.uniform(100, 500), 2) for symbol in SYMBOLS}

    def _get_next_ts(self, seconds_min=1, seconds_max=10):
        """Simulates chronological progression of time."""
        self.current_ts += timedelta(seconds=random.randint(seconds_min, seconds_max))
        return self.current_ts

    def _update_price(self, symbol):
        """Simulates small price walks."""
        change = random.uniform(-0.05, 0.05)
        self.price_map[symbol] = round(self.price_map[symbol] * (1 + change), 2)
        return self.price_map[symbol]

    def create_order(self, symbol, side, qty, price, status, negotiator_id, business_ids=None):
        """Generates an order event structure."""
        order_id = str(uuid.uuid4())
        event_id = str(uuid.uuid4())
        
        order_data = {
            "id_evento": event_id,
            "id_ordem": order_id,
            "ts_evento": self._get_next_ts().isoformat(),
            "id_negociador": negotiator_id,
            "simbolo": symbol,
            "parte": side,
            "qtde": qty,
            "preco": price,
            "status": status,
            "negocios": business_ids or [],
            "tipo_evento": "ordem"
        }
        return order_data

    def create_business(self, symbol, qty, price, buyer_id, seller_id, status="pendente-liquidacao"):
        """Generates a business (trade) event structure."""
        business_id = str(uuid.uuid4())
        event_id = str(uuid.uuid4())
        
        biz_data = {
            "id_evento": event_id,
            "id_negocio": business_id,
            "ts_evento": self._get_next_ts(1, 2).isoformat(),
            "id_negociador_compra": buyer_id,
            "id_negociador_venda": seller_id,
            "status": status,
            "simbolo": symbol,
            "qtde": qty,
            "preco": price,
            "tipo_evento": "negocio"
        }
        return biz_data

    def generate_all_data(self):
        """Orchestrates the creation of matches and cancellations."""
        
        # 1. Generate Matching Events
        for _ in range(self.num_matchings):
            symbol = random.choice(SYMBOLS)
            qty = random.choice([10, 50, 100, 500])
            price = self._update_price(symbol)
            status = "pendente-liquidacao" if random.random() < 0.1 else "finalizado"
            
            # Alternate roles
            buyer, seller = (UUID_NEGOCIADOR_1, UUID_NEGOCIADOR_2) if _ % 2 == 0 else (UUID_NEGOCIADOR_2, UUID_NEGOCIADOR_1)
            
            # Create Business first to get the UUID for referential integrity in orders
            biz = self.create_business(symbol, qty, price, buyer, seller, status)
            biz_uuid = [biz["id_negocio"]]
            
            # Create matching orders
            order_buy = self.create_order(symbol, "compra", qty, price, "finalizada", buyer, biz_uuid)
            order_sell = self.create_order(symbol, "venda", qty, price, "finalizada", seller, biz_uuid)
            
            self.events.extend([order_buy, order_sell, biz])

        # 2. Generate Cancelled Orders (No Matches)
        for side, count in [("compra", self.num_cancelled_buy), ("venda", self.num_cancelled_sell)]:
            for _ in range(count):
                symbol = random.choice(SYMBOLS)
                qty = random.randint(1, 100)
                price = self._update_price(symbol)
                negociador = random.choice([UUID_NEGOCIADOR_1, UUID_NEGOCIADOR_2])
                
                cancelled_order = self.create_order(symbol, side, qty, price, "cancelada", negociador)
                self.events.append(cancelled_order)

        # 3. Generate Pending Matching Orders
        for _ in range(self.num_pending_matching):
            symbol = random.choice(SYMBOLS)
            qty = random.randint(1, 100)
            price = self._update_price(symbol)
            side = random.choice(["compra", "venda"])
            negociador = random.choice([UUID_NEGOCIADOR_1, UUID_NEGOCIADOR_2])
            
            pending_order = self.create_order(symbol, side, qty, price, "pendente-matching", negociador)
            self.events.append(pending_order)

        # Sort all events by timestamp to ensure chronological insertion
        self.events.sort(key=lambda x: x['ts_evento'])
        return self.events

def insert_to_db(data_list, fixed_date):
    """Performs batch insertion into PostgreSQL."""
    query = "INSERT INTO evento (id_evento, data, evento) VALUES %s"
    
    # Prepare tuples for psycopg2
    # Column 1: UUID, Column 2: Date, Column 3: JSONB
    records = [
        (
            item["id_evento"], 
            fixed_date, 
            json.dumps(item)
        ) for item in data_list
    ]

    conn = None
    try:
        conn = psycopg2.connect(**DB_CONFIG)
        cur = conn.cursor()
        execute_values(cur, query, records)
        conn.commit()
        print(f"Successfully inserted {len(records)} events into 'evento' table.")
        cur.close()
    except Exception as e:
        print(f"Database error: {e}")
        if conn:
            conn.rollback()
    finally:
        if conn:
            conn.close()

parameters = {
    "num_matchings": 100_000,
    "num_cancelled_buy": 15,
    "num_cancelled_sell": 15,
    "num_pending_matching": 10,
    "default_date": "2023-10-27"
}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Populate database with simulated trading data")
    parser.add_argument('--num-matchings', type=int, default=parameters["num_matchings"], help='Number of matching events (each creates 2 orders + 1 business)')
    parser.add_argument('--num-cancelled-buy', type=int, default=parameters["num_cancelled_buy"], help='Number of cancelled buy orders')
    parser.add_argument('--num-cancelled-sell', type=int, default=parameters["num_cancelled_sell"], help='Number of cancelled sell orders')
    parser.add_argument('--num-pending-matching', type=int, default=parameters["num_pending_matching"], help='Number of pending matching orders')
    parser.add_argument('--date', type=str, default=parameters["default_date"], help='Fixed date for data column (YYYY-MM-DD)')
    args = parser.parse_args()

    FIXED_DATE = datetime.strptime(args.date, "%Y-%m-%d").date()

    simulator = MarketSimulator(args.num_matchings, args.num_cancelled_buy, args.num_cancelled_sell, args.num_pending_matching)
    print("Generating synthetic financial data...")
    simulated_data = simulator.generate_all_data()
    
    print("Connecting to database...")
    insert_to_db(simulated_data, FIXED_DATE)
