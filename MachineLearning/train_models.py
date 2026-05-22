import psycopg2
import pandas as pd
from sklearn.ensemble import RandomForestClassifier
from sklearn.preprocessing import StandardScaler
from sklearn.pipeline import Pipeline
from sklearn.model_selection import train_test_split
from sklearn.metrics import classification_report
import pickle
import os

DB_CONFIG = {
    "dbname": "stress_db",
    "user": "postgres",
    "password": "deliacirciu",
    "host": "localhost",
    "port": "5432"
}

MIN_SAMPLES_PER_USER = 50
MODEL_DIR = os.path.join(os.path.dirname(__file__), "models")
os.makedirs(MODEL_DIR, exist_ok=True)

# ── Conectare și încărcare date ───────────────────────────────────────────────
conn = psycopg2.connect(**DB_CONFIG)
df = pd.read_sql_query("""
    SELECT bpm, ibi, gsr, temp, label, user_id
    FROM sensor_readings
    WHERE label IN (0, 1)
      AND bpm  BETWEEN 30  AND 220
      AND gsr  >= 0
      AND ibi  BETWEEN 200 AND 2000
      AND temp BETWEEN 20  AND 45
""", conn)
conn.close()

if df.empty:
    print("❌ Nu există date etichetate valide.")
    exit()

print(f"\n📦 Total date etichetate: {len(df)}")
print(df['label'].value_counts().to_string())

X = df[['bpm', 'ibi', 'gsr', 'temp']]
y = df['label']

# ── Pipeline model ────────────────────────────────────────────────────────────
def build_model():
    return Pipeline([
        ('scaler', StandardScaler()),
        ('clf', RandomForestClassifier(
            n_estimators=200,
            max_depth=10,
            min_samples_leaf=5,
            random_state=42,
            class_weight='balanced'
        ))
    ])

# ── Evaluare model global ─────────────────────────────────────────────────────
print("\n📊 Evaluare model global (80/20 split):")
X_train, X_test, y_train, y_test = train_test_split(
    X, y, test_size=0.2, random_state=42, stratify=y
)
eval_model = build_model()
eval_model.fit(X_train, y_train)
print(classification_report(y_test, eval_model.predict(X_test),
                             target_names=['Relaxat (0)', 'Stresat (1)']))

# ── Antrenament global pe toate datele ────────────────────────────────────────
global_model = build_model()
global_model.fit(X, y)
with open(os.path.join(MODEL_DIR, 'base_model.pkl'), 'wb') as f:
    pickle.dump(global_model, f)
print("✅ Model global salvat: base_model.pkl")

# ── Modele per utilizator ─────────────────────────────────────────────────────
for user_id, group in df.groupby('user_id'):
    n = len(group)
    if n < MIN_SAMPLES_PER_USER:
        print(f"⚠️  User {user_id}: {n} mostre — sub limită, folosește modelul global.")
        continue

    if group['label'].nunique() < 2:
        print(f"⚠️  User {user_id}: doar o clasă prezentă — skip.")
        continue

    X_u = group[['bpm', 'ibi', 'gsr', 'temp']]
    y_u = group['label']

    user_model = build_model()
    user_model.fit(X_u, y_u)

    path = os.path.join(MODEL_DIR, f'user_{user_id}_model.pkl')
    with open(path, 'wb') as f:
        pickle.dump(user_model, f)
    print(f"✅ User {user_id}: model antrenat cu {n} mostre → user_{user_id}_model.pkl")

print("\n🎉 Antrenament finalizat.")