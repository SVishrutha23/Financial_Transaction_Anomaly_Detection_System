"""
ML Model Training Script for Fraud Detection
This script trains and evaluates multiple models for financial transaction fraud detection.
"""

import pandas as pd
import numpy as np
import matplotlib.pyplot as plt
import seaborn as sns
from datetime import datetime
import warnings
warnings.filterwarnings('ignore')

# ML Libraries
from sklearn.model_selection import train_test_split
from sklearn.preprocessing import StandardScaler, LabelEncoder
from sklearn.linear_model import LogisticRegression
from sklearn.ensemble import RandomForestClassifier, GradientBoostingClassifier
from sklearn.metrics import (
    accuracy_score, precision_score, recall_score, f1_score,
    confusion_matrix, roc_auc_score, roc_curve, classification_report
)
from imblearn.over_sampling import SMOTE
import joblib

# Set style
sns.set_style('whitegrid')
plt.rcParams['figure.figsize'] = (12, 6)

def load_and_explore_data():
    """Load and explore the dataset"""
    print("Loading dataset...")
    df = pd.read_csv('financial_transactions.csv')
    
    print(f"\nDataset Shape: {df.shape}")
    print(f"Class Distribution:")
    print(df['is_fraud'].value_counts())
    print(f"Fraud Percentage: {df['is_fraud'].mean() * 100:.2f}%")
    
    return df

def preprocess_data(df):
    """Preprocess the data"""
    print("\nPreprocessing data...")
    df_processed = df.copy()
    
    # Handle missing values
    df_processed['merchant_category'].fillna(df_processed['merchant_category'].mode()[0], inplace=True)
    df_processed['location'].fillna(df_processed['location'].mode()[0], inplace=True)
    
    print(f"Missing values after handling: {df_processed.isnull().sum().sum()}")
    
    return df_processed

def engineer_features(df_processed):
    """Engineer features for the model"""
    print("\nEngineering features...")
    
    # Convert timestamp to datetime
    df_processed['timestamp'] = pd.to_datetime(df_processed['timestamp'])
    
    # Time-based features
    df_processed['hour'] = df_processed['timestamp'].dt.hour
    df_processed['day_of_week'] = df_processed['timestamp'].dt.dayofweek
    df_processed['day_of_month'] = df_processed['timestamp'].dt.day
    df_processed['is_weekend'] = (df_processed['day_of_week'] >= 5).astype(int)
    df_processed['is_night'] = ((df_processed['hour'] >= 22) | (df_processed['hour'] <= 6)).astype(int)
    
    # Amount-based features
    df_processed['amount_log'] = np.log1p(df_processed['amount'])
    df_processed['amount_squared'] = df_processed['amount'] ** 2
    
    # Amount ranges
    def categorize_amount(amount):
        if amount < 50:
            return 'low'
        elif amount < 200:
            return 'medium'
        elif amount < 1000:
            return 'high'
        else:
            return 'very_high'
    
    df_processed['amount_category'] = df_processed['amount'].apply(categorize_amount)
    
    # User transaction frequency
    user_freq = df_processed.groupby('user_id').size().to_dict()
    df_processed['user_transaction_count'] = df_processed['user_id'].map(user_freq)
    
    # User average amount
    user_avg_amount = df_processed.groupby('user_id')['amount'].mean().to_dict()
    df_processed['user_avg_amount'] = df_processed['user_id'].map(user_avg_amount)
    
    # Amount deviation from user average
    df_processed['amount_deviation'] = abs(df_processed['amount'] - df_processed['user_avg_amount'])
    
    # Encode categorical variables
    label_encoders = {}
    categorical_cols = ['merchant_category', 'location', 'transaction_type', 'amount_category']
    
    for col in categorical_cols:
        le = LabelEncoder()
        df_processed[col + '_encoded'] = le.fit_transform(df_processed[col])
        label_encoders[col] = le
    
    # Encode user_id
    user_le = LabelEncoder()
    df_processed['user_id_encoded'] = user_le.fit_transform(df_processed['user_id'])
    label_encoders['user_id'] = user_le
    
    # Select features
    feature_columns = [
        'amount', 'amount_log', 'amount_squared',
        'hour', 'day_of_week', 'day_of_month', 'is_weekend', 'is_night',
        'merchant_category_encoded', 'location_encoded', 'transaction_type_encoded',
        'amount_category_encoded', 'user_id_encoded',
        'user_transaction_count', 'user_avg_amount', 'amount_deviation'
    ]
    
    X = df_processed[feature_columns]
    y = df_processed['is_fraud']
    
    print(f"Feature matrix shape: {X.shape}")
    print(f"Features used: {len(feature_columns)}")
    
    return X, y, label_encoders, feature_columns

def train_and_evaluate_models(X_train, X_test, y_train, y_test):
    """Train and evaluate multiple models"""
    print("\nTraining models...")
    
    # Scale features
    scaler = StandardScaler()
    X_train_scaled = scaler.fit_transform(X_train)
    X_test_scaled = scaler.transform(X_test)
    
    # Handle class imbalance using SMOTE
    print("Applying SMOTE...")
    smote = SMOTE(random_state=42)
    X_train_balanced, y_train_balanced = smote.fit_resample(X_train_scaled, y_train)
    
    models = {
        'Logistic Regression': LogisticRegression(random_state=42, max_iter=1000),
        'Random Forest': RandomForestClassifier(n_estimators=100, random_state=42, class_weight='balanced'),
        'Gradient Boosting': GradientBoostingClassifier(n_estimators=100, random_state=42)
    }
    
    results = {}
    
    for name, model in models.items():
        print(f"\nTraining {name}...")
        model.fit(X_train_balanced, y_train_balanced)
        
        y_pred = model.predict(X_test_scaled)
        y_pred_proba = model.predict_proba(X_test_scaled)[:, 1]
        
        results[name] = {
            'model': model,
            'accuracy': accuracy_score(y_test, y_pred),
            'precision': precision_score(y_test, y_pred),
            'recall': recall_score(y_test, y_pred),
            'f1': f1_score(y_test, y_pred),
            'roc_auc': roc_auc_score(y_test, y_pred_proba),
            'confusion_matrix': confusion_matrix(y_test, y_pred)
        }
        
        print(f"  Accuracy: {results[name]['accuracy']:.4f}")
        print(f"  Precision: {results[name]['precision']:.4f}")
        print(f"  Recall: {results[name]['recall']:.4f}")
        print(f"  F1-Score: {results[name]['f1']:.4f}")
        print(f"  ROC-AUC: {results[name]['roc_auc']:.4f}")
    
    return results, scaler

def select_and_save_best_model(results, scaler, label_encoders, feature_columns):
    """Select best model and save artifacts"""
    print("\nSelecting best model...")
    
    # Find best model by ROC-AUC
    best_name = max(results.keys(), key=lambda k: results[k]['roc_auc'])
    best_model = results[best_name]['model']
    
    print(f"Best model: {best_name} (ROC-AUC: {results[best_name]['roc_auc']:.4f})")
    
    # Save artifacts
    print("\nSaving model artifacts...")
    joblib.dump(best_model, 'fraud_detection_model.pkl')
    joblib.dump(scaler, 'scaler.pkl')
    joblib.dump(label_encoders, 'label_encoders.pkl')
    joblib.dump(feature_columns, 'feature_columns.pkl')
    
    print("Model artifacts saved successfully!")
    return best_model, best_name

def main():
    """Main training pipeline"""
    print("="*60)
    print("Financial Transaction Fraud Detection - Model Training")
    print("="*60)
    
    # Load data
    df = load_and_explore_data()
    
    # Preprocess
    df_processed = preprocess_data(df)
    
    # Engineer features
    X, y, label_encoders, feature_columns = engineer_features(df_processed)
    
    # Split data
    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.2, random_state=42, stratify=y
    )
    print(f"\nTrain set: {X_train.shape[0]} samples")
    print(f"Test set: {X_test.shape[0]} samples")
    
    # Train and evaluate
    results, scaler = train_and_evaluate_models(X_train, X_test, y_train, y_test)
    
    # Select and save best model
    best_model, best_name = select_and_save_best_model(results, scaler, label_encoders, feature_columns)
    
    # Print summary
    print("\n" + "="*60)
    print("Training Complete!")
    print("="*60)
    print("\nModel Comparison:")
    comparison_df = pd.DataFrame({
        'Model': list(results.keys()),
        'Accuracy': [r['accuracy'] for r in results.values()],
        'Precision': [r['precision'] for r in results.values()],
        'Recall': [r['recall'] for r in results.values()],
        'F1-Score': [r['f1'] for r in results.values()],
        'ROC-AUC': [r['roc_auc'] for r in results.values()]
    })
    print(comparison_df.to_string(index=False))

if __name__ == '__main__':
    main()

