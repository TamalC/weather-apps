package com.example.weather.consumer_app.controllers;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.weather.consumer_app.models.WeatherQueryRequest;
import com.example.weather.consumer_app.services.WeatherAnalyticsService;

@RestController
@RequestMapping("/api/analytics")
public class WeatherAnalyticsController {

    @Autowired
    private WeatherAnalyticsService analyticsService;

    /**
     * Endpoint to get weather statistics.
     * Example Payload:
     * {
     * "sensorIds": ["sensor-1", "sensor-2"],
     * "metrics": ["temperature", "humidity"],
     * "statistic": "avg",
     * "from": "now-7d",
     * "to": "now"
     * }
     */
    @PostMapping("/stats")
    public ResponseEntity<Map<String, Map<String, Double>>> getWeatherStats(@RequestBody WeatherQueryRequest request) {
        
        // 1. Basic Validation
        if (request.getMetrics() == null || request.getMetrics().isEmpty()) {
            return ResponseEntity.badRequest().header("Error", "At least one metric must be provided").build();
        }

        if (request.getStatistic() == null) {
            return ResponseEntity.badRequest().header("Error", "Statistic type (avg, min, max, sum) is required").build();
        }

        // 2. Date Math Validation Note:
        // Since we are using "now-7d", we can't easily calculate the duration in Java 
        // without parsing. For now, we allow Elasticsearch to handle the range.
        // If "from" or "to" are null, the Service will default to "now-24h" and "now".
        
        try {
        	Map<String, Map<String, Double>> results = analyticsService.getStats(request);
            return ResponseEntity.ok(results);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
