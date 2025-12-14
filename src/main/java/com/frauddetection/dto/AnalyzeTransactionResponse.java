package com.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalyzeTransactionResponse {
    private String transactionId;
    private BigDecimal fraudProbability;
    private String riskLevel;
    private String recommendation;
    private Boolean isFraud;
    private Map<String, Object> modelMetadata;
}

