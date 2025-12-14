"""
Script to generate a synthetic financial transactions dataset
for fraud detection model training.
"""

import pandas as pd
import numpy as np
from datetime import datetime, timedelta
import random

# Set random seed for reproducibility
np.random.seed(42)
random.seed(42)

# Configuration
NUM_TRANSACTIONS = 400  # Between 200-500 as required
FRAUD_RATIO = 0.2  # 20% fraudulent transactions

# Merchant categories
MERCHANT_CATEGORIES = [
    'GROCERY', 'RESTAURANT', 'GAS_STATION', 'ONLINE_SHOPPING',
    'ENTERTAINMENT', 'TRAVEL', 'UTILITIES', 'HEALTHCARE',
    'RETAIL', 'EDUCATION', 'AUTOMOTIVE', 'PHARMACY'
]

# Transaction types
TRANSACTION_TYPES = ['DEBIT', 'CREDIT', 'ONLINE', 'ATM', 'POS']

# Locations (simplified)
LOCATIONS = [
    'New York', 'Los Angeles', 'Chicago', 'Houston', 'Phoenix',
    'Philadelphia', 'San Antonio', 'San Diego', 'Dallas', 'San Jose',
    'Austin', 'Jacksonville', 'Fort Worth', 'Columbus', 'Charlotte'
]

# Generate user IDs
NUM_USERS = 50
user_ids = [f'USER_{i:04d}' for i in range(1, NUM_USERS + 1)]

def generate_legitimate_transaction(transaction_id, start_date):
    """Generate a legitimate transaction"""
    # Random time within 30 days
    days_offset = random.randint(0, 30)
    hours_offset = random.randint(0, 23)
    minutes_offset = random.randint(0, 59)
    timestamp = start_date + timedelta(days=days_offset, hours=hours_offset, minutes=minutes_offset)
    
    # Legitimate transactions: typically smaller amounts, normal patterns
    amount = np.random.lognormal(mean=3.5, sigma=1.2)  # Most transactions $20-$500
    amount = min(amount, 2000)  # Cap at $2000
    
    merchant_category = random.choice(MERCHANT_CATEGORIES)
    location = random.choice(LOCATIONS)
    user_id = random.choice(user_ids)
    transaction_type = random.choice(TRANSACTION_TYPES)
    
    return {
        'transaction_id': transaction_id,
        'amount': round(amount, 2),
        'timestamp': timestamp.strftime('%Y-%m-%d %H:%M:%S'),
        'merchant_category': merchant_category,
        'location': location,
        'user_id': user_id,
        'transaction_type': transaction_type,
        'is_fraud': 0
    }

def generate_fraudulent_transaction(transaction_id, start_date):
    """Generate a fraudulent transaction with suspicious patterns"""
    # Random time
    days_offset = random.randint(0, 30)
    hours_offset = random.randint(0, 23)
    minutes_offset = random.randint(0, 59)
    timestamp = start_date + timedelta(days=days_offset, hours=hours_offset, minutes=minutes_offset)
    
    # Fraudulent transactions: often larger amounts, unusual times, or suspicious patterns
    fraud_pattern = random.choice(['large_amount', 'odd_time', 'unusual_location', 'rapid_succession'])
    
    if fraud_pattern == 'large_amount':
        amount = np.random.lognormal(mean=6, sigma=1.5)  # Large amounts
        amount = min(amount, 10000)
    elif fraud_pattern == 'odd_time':
        amount = np.random.lognormal(mean=4, sigma=1.3)
        hours_offset = random.choice([2, 3, 4, 5])  # Very early morning
        timestamp = start_date + timedelta(days=days_offset, hours=hours_offset, minutes=minutes_offset)
    else:
        amount = np.random.lognormal(mean=5, sigma=1.4)
    
    # Fraudulent transactions might use unusual merchant categories or locations
    if random.random() < 0.3:
        merchant_category = random.choice(['ONLINE_SHOPPING', 'TRAVEL', 'ENTERTAINMENT'])
    else:
        merchant_category = random.choice(MERCHANT_CATEGORIES)
    
    location = random.choice(LOCATIONS)
    user_id = random.choice(user_ids)
    transaction_type = random.choice(TRANSACTION_TYPES)
    
    return {
        'transaction_id': transaction_id,
        'amount': round(amount, 2),
        'timestamp': timestamp.strftime('%Y-%m-%d %H:%M:%S'),
        'merchant_category': merchant_category,
        'location': location,
        'user_id': user_id,
        'transaction_type': transaction_type,
        'is_fraud': 1
    }

def generate_dataset():
    """Generate the complete dataset"""
    transactions = []
    start_date = datetime(2024, 1, 1)
    
    num_fraud = int(NUM_TRANSACTIONS * FRAUD_RATIO)
    num_legitimate = NUM_TRANSACTIONS - num_fraud
    
    # Generate legitimate transactions
    for i in range(1, num_legitimate + 1):
        transactions.append(generate_legitimate_transaction(f'TXN_{i:05d}', start_date))
    
    # Generate fraudulent transactions
    for i in range(num_legitimate + 1, NUM_TRANSACTIONS + 1):
        transactions.append(generate_fraudulent_transaction(f'TXN_{i:05d}', start_date))
    
    # Shuffle transactions
    random.shuffle(transactions)
    
    # Create DataFrame
    df = pd.DataFrame(transactions)
    
    # Add some missing values (5% of data)
    missing_indices = random.sample(range(len(df)), int(len(df) * 0.05))
    for idx in missing_indices:
        col = random.choice(['merchant_category', 'location'])
        df.at[idx, col] = None
    
    return df

if __name__ == '__main__':
    print("Generating financial transactions dataset...")
    df = generate_dataset()
    
    # Save to CSV
    df.to_csv('financial_transactions.csv', index=False)
    print(f"Dataset generated successfully!")
    print(f"Total transactions: {len(df)}")
    print(f"Legitimate: {len(df[df['is_fraud'] == 0])} ({len(df[df['is_fraud'] == 0])/len(df)*100:.1f}%)")
    print(f"Fraudulent: {len(df[df['is_fraud'] == 1])} ({len(df[df['is_fraud'] == 1])/len(df)*100:.1f}%)")
    print(f"\nDataset saved to 'financial_transactions.csv'")
    print("\nFirst few rows:")
    print(df.head(10))

