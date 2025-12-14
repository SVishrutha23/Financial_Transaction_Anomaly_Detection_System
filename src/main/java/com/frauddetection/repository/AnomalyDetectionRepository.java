package com.frauddetection.repository;

import com.frauddetection.entity.AnomalyDetection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface AnomalyDetectionRepository extends JpaRepository<AnomalyDetection, String> {
    @Query("SELECT COUNT(a) FROM AnomalyDetection a WHERE a.isFraud = true")
    Long countFraudulentTransactions();
    
    @Query("SELECT a.riskLevel, COUNT(a) FROM AnomalyDetection a GROUP BY a.riskLevel")
    List<Object[]> countByRiskLevel();
    
    @Query("SELECT a.recommendation, COUNT(a) FROM AnomalyDetection a GROUP BY a.recommendation")
    List<Object[]> countByRecommendation();
    
    @Query("SELECT AVG(a.fraudProbability) FROM AnomalyDetection a")
    BigDecimal getAverageFraudProbability();
}

