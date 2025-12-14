package com.frauddetection.controller;

import com.frauddetection.dto.*;
import com.frauddetection.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "*")
public class TransactionController {
    
    @Autowired
    private TransactionService transactionService;
    
    @PostMapping("/analyze")
    public ResponseEntity<AnalyzeTransactionResponse> analyzeTransaction(
            @Valid @RequestBody AnalyzeTransactionRequest request) {
        AnalyzeTransactionResponse response = transactionService.analyzeTransaction(request);
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/batch")
    public ResponseEntity<BatchAnalyzeResponse> batchAnalyze(
            @Valid @RequestBody BatchAnalyzeRequest request) {
        BatchAnalyzeResponse response = transactionService.batchAnalyze(request);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/stats")
    public ResponseEntity<StatsResponse> getStats() {
        StatsResponse response = transactionService.getStats();
        return ResponseEntity.ok(response);
    }
}

