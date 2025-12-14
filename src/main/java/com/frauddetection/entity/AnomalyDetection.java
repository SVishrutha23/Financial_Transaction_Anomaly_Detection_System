package com.frauddetection.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "anomaly_detections")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnomalyDetection {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    
    @OneToOne
    @JoinColumn(name = "transaction_id")
    private Transaction transaction;
    
    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal fraudProbability;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RiskLevel riskLevel;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Recommendation recommendation;
    
    @Column(nullable = false)
    private Boolean isFraud;
    
    @Column(columnDefinition = "TEXT")
    private String modelMetadata;
    
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
    
    public enum RiskLevel {
        Low, Medium, High
    }
    
    public enum Recommendation {
        Approve, Review, Block
    }
}

