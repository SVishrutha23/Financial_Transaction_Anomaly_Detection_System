package com.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchAnalyzeResponse {
    private Integer totalProcessed;
    private List<AnalyzeTransactionResponse> results;
    private Summary summary;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Summary {
        private Long totalFraud;
        private Long totalReview;
        private Long totalBlock;
        private Long totalApprove;
    }
}

