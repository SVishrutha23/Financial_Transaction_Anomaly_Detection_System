package com.frauddetection.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AnalyzeTransactionRequest {
    @NotBlank(message = "Transaction ID is required")
    private String transactionId;
    
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Amount must be greater than 0")
    private BigDecimal amount;
    
    @NotNull(message = "Timestamp is required")
    private LocalDateTime timestamp;
    
    @NotBlank(message = "Merchant category is required")
    private String merchantCategory;
    
    @NotBlank(message = "Location is required")
    private String location;
    
    @NotBlank(message = "Transaction type is required")
    private String transactionType;
    
    private String userId;
}

