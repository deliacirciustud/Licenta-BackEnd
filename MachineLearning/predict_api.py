from flask import Flask, request, jsonify
import pickle
import numpy as np
import os
import argparse

app = Flask(__name__)

BASE_DIR  = os.path.dirname(__file__)
MODEL_DIR = os.path.join(BASE_DIR, 'models')

def load_model(user_id):
    user_path = os.path.join(MODEL_DIR, f'user_{user_id}_model.pkl')
    if os.path.exists(user_path):
        with open(user_path, 'rb') as f:
            return pickle.load(f)
    base_path = os.path.join(MODEL_DIR, 'base_model.pkl')
    with open(base_path, 'rb') as f:
        return pickle.load(f)

@app.route('/predict', methods=['POST'])
def predict():
    data     = request.json
    features = np.array(data['features']).reshape(1, -1)  # [bpm, ibi, gsr, temp]
    user_id  = data['userId']

    model = load_model(user_id)
    proba = model.predict_proba(features)[0]
    stress_probability = float(proba[1])  # probabilitatea clasei 1 (stresat)
    raw_score = round(stress_probability * 100, 2)

    # Netezirea se face doar în Angular (ML_SMOOTHING_ALPHA = 0.4)
    # Flask returnează scorul brut
    return jsonify({
        'stress_probability': stress_probability,
        'stress_score':       raw_score,
        'stress_level':       1 if stress_probability > 0.5 else 0
    })

@app.route('/retrain', methods=['POST'])
def retrain():
    data    = request.json
    user_id = data['userId']
    X       = np.array(data['X'])
    y       = np.array(data['y'])

    if len(X) < 10:
        return jsonify({'error': 'Not enough data to retrain'}), 400

    from sklearn.ensemble import RandomForestClassifier
    from sklearn.preprocessing import StandardScaler
    from sklearn.pipeline import Pipeline

    model = Pipeline([
        ('scaler', StandardScaler()),
        ('clf', RandomForestClassifier(
            n_estimators=200,
            max_depth=10,
            min_samples_leaf=5,
            random_state=42,
            class_weight='balanced'
        ))
    ])
    model.fit(X, y)

    path = os.path.join(MODEL_DIR, f'user_{user_id}_model.pkl')
    with open(path, 'wb') as f:
        pickle.dump(model, f)

    return jsonify({
        'message': f'Model for user {user_id} retrained with {len(X)} samples.'
    })

@app.route('/health', methods=['GET'])
def health():
    base_exists = os.path.exists(os.path.join(MODEL_DIR, 'base_model.pkl'))
    return jsonify({
        'status': 'ok',
        'base_model': base_exists
    })

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--port', type=int, default=5000)
    args = parser.parse_args()

    os.makedirs(MODEL_DIR, exist_ok=True)
    print(f"Starting ML server on port {args.port}")
    app.run(host='0.0.0.0', port=args.port, debug=False, use_reloader=False)