package com.frauddetection.service;

import com.frauddetection.dto.AnalyzeTransactionResponse;
import com.frauddetection.entity.AnomalyDetection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Service
public class MlIntegrationService {
    private static final Logger logger = LoggerFactory.getLogger(MlIntegrationService.class);
    private static final String PYTHON_SCRIPT = "scripts/predict_fraud.py";
    private static final String MODEL_PATH = "fraud_detection_model.pkl";
    
    public AnalyzeTransactionResponse predictFraud(com.frauddetection.dto.AnalyzeTransactionRequest request) {
        try {
            // Check if model files exist
            if (!checkModelFiles()) {
                logger.warn("Model files not found, using fallback prediction");
                return fallbackPrediction(request);
            }
            
            // Prepare transaction data as JSON
            String transactionJson = buildTransactionJson(request);
            
            // Execute Python script
            ProcessBuilder processBuilder = new ProcessBuilder(
                "python", PYTHON_SCRIPT, transactionJson
            );
            processBuilder.redirectErrorStream(true);
            
            Process process = processBuilder.start();
            
            // Read output
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line);
                }
            }
            
            int exitCode = process.waitFor();
            
            if (exitCode != 0) {
                logger.error("Python script execution failed with exit code: {}", exitCode);
                return fallbackPrediction(request);
            }
            
            // Parse JSON response
            return parsePythonResponse(output.toString(), request.getTransactionId());
            
        } catch (Exception e) {
            logger.error("Error in fraud prediction: ", e);
            return fallbackPrediction(request);
        }
    }
    
    private boolean checkModelFiles() {
        return Files.exists(Paths.get(MODEL_PATH)) &&
               Files.exists(Paths.get("scaler.pkl")) &&
               Files.exists(Paths.get("label_encoders.pkl")) &&
               Files.exists(Paths.get("feature_columns.pkl"));
    }
    
    private String buildTransactionJson(com.frauddetection.dto.AnalyzeTransactionRequest request) {
        // Build JSON string manually (or use Jackson if preferred)
        return String.format(
            "{\"transaction_id\":\"%s\",\"amount\":%s,\"timestamp\":\"%s\",\"merchant_category\":\"%s\",\"location\":\"%s\",\"transaction_type\":\"%s\",\"user_id\":\"%s\"}",
            request.getTransactionId(),
            request.getAmount(),
            request.getTimestamp().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            request.getMerchantCategory(),
            request.getLocation(),
            request.getTransactionType(),
            request.getUserId() != null ? request.getUserId() : "UNKNOWN"
        );
    }
    
    private AnalyzeTransactionResponse parsePythonResponse(String jsonResponse, String transactionId) {
        // Simple JSON parsing (or use Jackson ObjectMapper)
        // For now, using fallback - in production, use proper JSON parsing
        try {
            // Extract values from JSON (simplified - use Jackson in production)
            double fraudProb = extractDouble(jsonResponse, "fraudProbability");
            boolean isFraud = extractBoolean(jsonResponse, "isFraud");
            String riskLevel = extractString(jsonResponse, "riskLevel");
            String recommendation = extractString(jsonResponse, "recommendation");
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("model_version", "1.0");
            metadata.put("method", "ml_model");
            
            return new AnalyzeTransactionResponse(
                transactionId,
                BigDecimal.valueOf(fraudProb).setScale(4, RoundingMode.HALF_UP),
                riskLevel,
                recommendation,
                isFraud,
                metadata
            );
        } catch (Exception e) {
            logger.error("Error parsing Python response: ", e);
            return fallbackPrediction(null);
        }
    }
    
    // Helper methods for simple JSON parsing
    private double extractDouble(String json, String key) {
        String pattern = "\"" + key + "\":";
        int start = json.indexOf(pattern) + pattern.length();
        int end = json.indexOf(",", start);
        if (end == -1) end = json.indexOf("}", start);
        String value = json.substring(start, end).trim();
        return Double.parseDouble(value);
    }
    
    private boolean extractBoolean(String json, String key) {
        String pattern = "\"" + key + "\":";
        int start = json.indexOf(pattern) + pattern.length();
        int end = json.indexOf(",", start);
        if (end == -1) end = json.indexOf("}", start);
        String value = json.substring(start, end).trim();
        return Boolean.parseBoolean(value);
    }
    
    private String extractString(String json, String key) {
        String pattern = "\"" + key + "\":\"";
        int start = json.indexOf(pattern) + pattern.length();
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }
    
    private AnalyzeTransactionResponse fallbackPrediction(com.frauddetection.dto.AnalyzeTransactionRequest request) {
        // Rule-based fallback
        double amount = request != null ? request.getAmount().doubleValue() : 0;
        int hour = request != null ? request.getTimestamp().getHour() : 12;
        
        double fraudProbability = 0.1;
        
        if (amount > 5000) fraudProbability += 0.3;
        if (amount > 10000) fraudProbability += 0.2;
        if (hour >= 2 && hour <= 5) fraudProbability += 0.2;
        if (request != null && "ONLINE_SHOPPING".equals(request.getMerchantCategory()) && amount > 1000) {
            fraudProbability += 0.15;
        }
        
        fraudProbability = Math.min(fraudProbability, 0.95);
        
        String riskLevel = fraudProbability < 0.3 ? "Low" : 
                          fraudProbability < 0.7 ? "Medium" : "High";
        String recommendation = fraudProbability < 0.3 ? "Approve" :
                               fraudProbability < 0.7 ? "Review" : "Block";
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("method", "fallback");
        metadata.put("version", "1.0");
        
        return new AnalyzeTransactionResponse(
            request != null ? request.getTransactionId() : "UNKNOWN",
            BigDecimal.valueOf(fraudProbability).setScale(4, RoundingMode.HALF_UP),
            riskLevel,
            recommendation,
            fraudProbability > 0.5,
            metadata
        );
    }
}

