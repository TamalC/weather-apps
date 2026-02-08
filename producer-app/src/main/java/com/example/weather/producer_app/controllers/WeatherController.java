package com.example.weather.producer_app.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.weather.producer_app.models.WeatherMetric;

@RestController
@RequestMapping("/api/weather")
public class WeatherController {
	
	@Autowired
    private KafkaTemplate<String, WeatherMetric> kafkaTemplate;

    @PostMapping("/publish")
    public String publish(@RequestBody WeatherMetric metric) {
    	// Only set the timestamp if the sensor didn't provide one
        if (metric.getTimestamp() == null) {
            metric.setTimestamp(System.currentTimeMillis());
        }
        kafkaTemplate.send("weather", metric.getSensorId(), metric);
        return "Metric published!";
    }
}
