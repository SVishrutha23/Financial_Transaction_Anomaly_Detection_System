# Financial Transaction Anomaly Detection System

This project implements a machine learning system to detect fraudulent transactions in financial data using Spring Boot REST API.

## Requirements

1. Dataset with 400 transactions (80% legitimate, 20% fraudulent)
2. ML Model: Logistic Regression, Random Forest, Gradient Boosting
3. REST API: Spring Boot with 3 endpoints
4. Database: H2 or MySQL

## Tech Stack

- Java 17 + Spring Boot 3.2.0
- Maven
- H2 Database (MySQL optional)
- Python 3.8+ (scikit-learn, pandas, numpy, imbalanced-learn)

## Setup

### 1. Install Python packages

```bash
pip install -r requirements.txt
```

### 2. Generate dataset

```bash
python generate_dataset.py
```

This creates `financial_transactions.csv` with 400 transactions.

### 3. Train ML model

```bash
python train_model.py
```

This will train 3 models and save the best one as `.pkl` files:
- fraud_detection_model.pkl
- scaler.pkl
- label_encoders.pkl
- feature_columns.pkl

### 4. Build and run Spring Boot

```bash
mvn clean install
mvn spring-boot:run
```

API runs on http://localhost:8080

## API Endpoints

### POST /api/transactions/analyze

Analyze single transaction for fraud.

**Request:**
```json
{
  "transactionId": "TXN_00001",
  "amount": 150.75,
  "timestamp": "2024-01-15T10:30:00",
  "merchantCategory": "GROCERY",
  "location": "New York",
  "transactionType": "DEBIT",
  "userId": "USER_0001"
}
```

**Response:**
```json
{
  "transactionId": "TXN_00001",
  "fraudProbability": 0.1234,
  "riskLevel": "Low",
  "recommendation": "Approve",
  "isFraud": false
}
```

### POST /api/transactions/batch

Analyze multiple transactions.

**Request:**
```json
{
  "transactions": [
    {
      "transactionId": "TXN_00001",
      "amount": 150.75,
      "timestamp": "2024-01-15T10:30:00",
      "merchantCategory": "GROCERY",
      "location": "New York",
      "transactionType": "DEBIT"
    }
  ]
}
```

### GET /api/transactions/stats

Get fraud detection statistics.

**Response:**
```json
{
  "totalTransactions": 100,
  "totalAnomalies": 20,
  "fraudRate": 20.0,
  "riskLevelDistribution": {
    "Low": 60,
    "Medium": 25,
    "High": 15
  },
  "recommendationDistribution": {
    "Approve": 60,
    "Review": 25,
    "Block": 15
  },
  "averageFraudProbability": 0.3456
}
```

## Database

### H2 (Default)

- URL: jdbc:h2:mem:frauddetection
- Console: http://localhost:8080/h2-console
- Username: sa
- Password: (empty)

### MySQL

1. Create database:
```sql
CREATE DATABASE fraud_detection;
```

2. Update `src/main/resources/application-mysql.properties`

3. Run with profile:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

## Model Performance

After training, typical results:
- Accuracy: 0.85-0.95
- Precision: 0.80-0.90
- Recall: 0.75-0.85
- F1-Score: 0.77-0.87
- ROC-AUC: 0.90-0.95

## Testing

Use Postman or cURL to test endpoints. Base URL: http://localhost:8080/api

Example with cURL:
```bash
curl -X POST http://localhost:8080/api/transactions/analyze \
  -H "Content-Type: application/json" \
  -d '{"transactionId":"TXN_001","amount":150.75,"timestamp":"2024-01-15T10:30:00","merchantCategory":"GROCERY","location":"New York","transactionType":"DEBIT"}'
```

## Project Structure

```
src/main/java/com/frauddetection/
├── FraudDetectionApplication.java
├── controller/
│   ├── TransactionController.java
│   └── HealthController.java
├── service/
│   ├── TransactionService.java
│   └── MlIntegrationService.java
├── entity/
│   ├── Transaction.java
│   └── AnomalyDetection.java
├── repository/
│   ├── TransactionRepository.java
│   └── AnomalyDetectionRepository.java
└── dto/
    └── (Request/Response DTOs)
```

## Files

- `generate_dataset.py` - Creates CSV dataset
- `train_model.py` - Trains ML models
- `financial_transactions.csv` - Sample dataset
- `scripts/predict_fraud.py` - Python script for predictions
- `pom.xml` - Maven configuration
- `requirements.txt` - Python dependencies
