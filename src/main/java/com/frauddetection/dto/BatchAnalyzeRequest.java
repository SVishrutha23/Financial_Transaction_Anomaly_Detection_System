package com.frauddetection.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class BatchAnalyzeRequest {
    @NotEmpty(message = "Transactions list cannot be empty")
    @Valid
    private List<AnalyzeTransactionRequest> transactions;
}

