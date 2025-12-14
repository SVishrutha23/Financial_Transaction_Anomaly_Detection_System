package com.frauddetection.service;

import com.frauddetection.dto.*;
import com.frauddetection.entity.AnomalyDetection;
import com.frauddetection.entity.Transaction;
import com.frauddetection.repository.AnomalyDetectionRepository;
import com.frauddetection.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TransactionService {
    private static final Logger logger = LoggerFactory.getLogger(TransactionService.class);
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private AnomalyDetectionRepository anomalyDetectionRepository;
    
    @Autowired
    private MlIntegrationService mlIntegrationService;
    
    @Transactional
    public AnalyzeTransactionResponse analyzeTransaction(AnalyzeTransactionRequest request) {
        // Get ML prediction
        AnalyzeTransactionResponse prediction = mlIntegrationService.predictFraud(request);
        
        // Save transaction
        Transaction transaction = new Transaction();
        transaction.setTransactionId(request.getTransactionId());
        transaction.setAmount(request.getAmount());
        transaction.setTimestamp(request.getTimestamp());
        transaction.setMerchantCategory(request.getMerchantCategory());
        transaction.setLocation(request.getLocation());
        transaction.setTransactionType(request.getTransactionType());
        transaction.setUserId(request.getUserId());
        
        Transaction savedTransaction = transactionRepository.save(transaction);
        
        // Save anomaly detection result
        AnomalyDetection anomalyDetection = new AnomalyDetection();
        anomalyDetection.setTransaction(savedTransaction);
        anomalyDetection.setFraudProbability(prediction.getFraudProbability());
        anomalyDetection.setRiskLevel(AnomalyDetection.RiskLevel.valueOf(prediction.getRiskLevel()));
        anomalyDetection.setRecommendation(AnomalyDetection.Recommendation.valueOf(prediction.getRecommendation()));
        anomalyDetection.setIsFraud(prediction.getIsFraud());
        
        // Convert metadata to JSON string
        if (prediction.getModelMetadata() != null) {
            anomalyDetection.setModelMetadata(prediction.getModelMetadata().toString());
        }
        
        anomalyDetectionRepository.save(anomalyDetection);
        
        return prediction;
    }
    
    @Transactional
    public BatchAnalyzeResponse batchAnalyze(BatchAnalyzeRequest request) {
        List<AnalyzeTransactionResponse> results = new ArrayList<>();
        
        for (AnalyzeTransactionRequest transactionRequest : request.getTransactions()) {
            try {
                AnalyzeTransactionResponse result = analyzeTransaction(transactionRequest);
                results.add(result);
            } catch (Exception e) {
                logger.error("Error analyzing transaction {}: ", transactionRequest.getTransactionId(), e);
                // Create error response
                AnalyzeTransactionResponse errorResult = new AnalyzeTransactionResponse();
                errorResult.setTransactionId(transactionRequest.getTransactionId());
                errorResult.setFraudProbability(BigDecimal.ZERO);
                errorResult.setRiskLevel("Low");
                errorResult.setRecommendation("Review");
                errorResult.setIsFraud(false);
                Map<String, Object> metadata = new HashMap<>();
                metadata.put("error", "Failed to analyze transaction");
                errorResult.setModelMetadata(metadata);
                results.add(errorResult);
            }
        }
        
        // Calculate summary
        long totalFraud = results.stream().filter(AnalyzeTransactionResponse::getIsFraud).count();
        long totalReview = results.stream()
            .filter(r -> "Review".equals(r.getRecommendation())).count();
        long totalBlock = results.stream()
            .filter(r -> "Block".equals(r.getRecommendation())).count();
        long totalApprove = results.stream()
            .filter(r -> "Approve".equals(r.getRecommendation())).count();
        
        BatchAnalyzeResponse.Summary summary = new BatchAnalyzeResponse.Summary(
            totalFraud, totalReview, totalBlock, totalApprove
        );
        
        return new BatchAnalyzeResponse(
            results.size(),
            results,
            summary
        );
    }
    
    public StatsResponse getStats() {
        long totalTransactions = transactionRepository.countAllTransactions();
        long totalAnomalies = anomalyDetectionRepository.countFraudulentTransactions();
        
        double fraudRate = totalTransactions > 0 ? 
            (double) totalAnomalies / totalTransactions * 100 : 0.0;
        
        // Risk level distribution
        List<Object[]> riskLevelResults = anomalyDetectionRepository.countByRiskLevel();
        Map<String, Long> riskLevelDistribution = new HashMap<>();
        for (Object[] result : riskLevelResults) {
            AnomalyDetection.RiskLevel level = (AnomalyDetection.RiskLevel) result[0];
            Long count = (Long) result[1];
            riskLevelDistribution.put(level.name(), count);
        }
        
        // Recommendation distribution
        List<Object[]> recommendationResults = anomalyDetectionRepository.countByRecommendation();
        Map<String, Long> recommendationDistribution = new HashMap<>();
        for (Object[] result : recommendationResults) {
            AnomalyDetection.Recommendation rec = (AnomalyDetection.Recommendation) result[0];
            Long count = (Long) result[1];
            recommendationDistribution.put(rec.name(), count);
        }
        
        BigDecimal avgFraudProbability = anomalyDetectionRepository.getAverageFraudProbability();
        if (avgFraudProbability == null) {
            avgFraudProbability = BigDecimal.ZERO;
        }
        
        return new StatsResponse(
            totalTransactions,
            totalAnomalies,
            fraudRate,
            riskLevelDistribution,
            recommendationDistribution,
            avgFraudProbability,
            LocalDateTime.now()
        );
    }
}

