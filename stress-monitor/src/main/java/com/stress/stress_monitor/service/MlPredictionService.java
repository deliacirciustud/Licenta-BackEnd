package com.stress.stress_monitor.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;
import java.util.Map;
import java.util.List;

@Service
public class MlPredictionService {

    private static final String ML_URL = "http://localhost:5000/predict";
    private final RestTemplate restTemplate = new RestTemplate();

    public Integer getStressScore(Long userId, List<Number> features) {
        try {
            Map<String, Object> request = Map.of(
                    "userId", userId,
                    "features", features
            );
            Map<String, Object> response = restTemplate.postForObject(ML_URL, request, Map.class);
            if (response != null && response.containsKey("stress_score")) {
                Object score = response.get("stress_score");
                if (score instanceof Number) {
                    return ((Number) score).intValue();
                }
            }
            return null;
        } catch (RestClientException e) {
            System.err.println("ML server error: " + e.getMessage());
            return null;
        }
    }
}