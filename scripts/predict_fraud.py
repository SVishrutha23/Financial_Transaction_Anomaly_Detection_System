import sys
import json
import joblib
import pandas as pd
import numpy as np
from datetime import datetime
import os

# Load model artifacts
base_path = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
model_path = os.path.join(base_path, 'fraud_detection_model.pkl')
scaler_path = os.path.join(base_path, 'scaler.pkl')
encoders_path = os.path.join(base_path, 'label_encoders.pkl')
features_path = os.path.join(base_path, 'feature_columns.pkl')

try:
    model = joblib.load(model_path)
    scaler = joblib.load(scaler_path)
    label_encoders = joblib.load(encoders_path)
    feature_columns = joblib.load(features_path)
except Exception as e:
    print(json.dumps({"error": str(e)}), file=sys.stderr)
    sys.exit(1)

def predict_fraud(transaction_data):
    try:
        # Parse transaction data
        df = pd.DataFrame([transaction_data])
        df['timestamp'] = pd.to_datetime(df['timestamp'])
        
        # Feature engineering (same as training)
        df['hour'] = df['timestamp'].dt.hour
        df['day_of_week'] = df['timestamp'].dt.dayofweek
        df['day_of_month'] = df['timestamp'].dt.day
        df['is_weekend'] = (df['day_of_week'] >= 5).astype(int)
        df['is_night'] = ((df['hour'] >= 22) | (df['hour'] <= 6)).astype(int)
        
        df['amount_log'] = np.log1p(df['amount'])
        df['amount_squared'] = df['amount'] ** 2
        
        def categorize_amount(amount):
            if amount < 50:
                return 'low'
            elif amount < 200:
                return 'medium'
            elif amount < 1000:
                return 'high'
            else:
                return 'very_high'
        
        df['amount_category'] = df['amount'].apply(categorize_amount)
        
        # Encode categorical variables
        for col in ['merchant_category', 'location', 'transaction_type', 'amount_category']:
            if col in label_encoders:
                le = label_encoders[col]
                # Handle unseen categories
                try:
                    df[col + '_encoded'] = le.transform(df[col])
                except ValueError:
                    # If category not seen during training, use most common
                    df[col + '_encoded'] = 0
        
        # User features (simplified - would need user history in real scenario)
        df['user_transaction_count'] = 1  # Default
        df['user_avg_amount'] = df['amount']  # Default
        df['amount_deviation'] = 0  # Default
        
        if 'user_id' in label_encoders:
            le = label_encoders['user_id']
            try:
                df['user_id_encoded'] = le.transform(df['user_id'])
            except ValueError:
                df['user_id_encoded'] = 0
        else:
            df['user_id_encoded'] = 0
        
        # Select features
        X = df[feature_columns].fillna(0)
        
        # Scale features
        X_scaled = scaler.transform(X)
        
        # Predict
        fraud_probability = model.predict_proba(X_scaled)[0][1]
        is_fraud = fraud_probability > 0.5
        
        # Determine risk level and recommendation
        if fraud_probability < 0.3:
            risk_level = 'Low'
            recommendation = 'Approve'
        elif fraud_probability < 0.7:
            risk_level = 'Medium'
            recommendation = 'Review'
        else:
            risk_level = 'High'
            recommendation = 'Block'
        
        return {
            'fraudProbability': float(fraud_probability),
            'isFraud': bool(is_fraud),
            'riskLevel': risk_level,
            'recommendation': recommendation,
            'modelMetadata': {
                'model_version': '1.0',
                'features_used': len(feature_columns)
            }
        }
    except Exception as e:
        raise Exception(f"Prediction error: {str(e)}")

if __name__ == '__main__':
    try:
        transaction_data = json.loads(sys.argv[1])
        result = predict_fraud(transaction_data)
        print(json.dumps(result))
    except Exception as e:
        print(json.dumps({"error": str(e)}), file=sys.stderr)
        sys.exit(1)

