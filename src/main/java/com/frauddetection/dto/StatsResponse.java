package com.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatsResponse {
    private Long totalTransactions;
    private Long totalAnomalies;
    private Double fraudRate;
    private Map<String, Long> riskLevelDistribution;
    private Map<String, Long> recommendationDistribution;
    private BigDecimal averageFraudProbability;
    private LocalDateTime lastUpdated;
}

