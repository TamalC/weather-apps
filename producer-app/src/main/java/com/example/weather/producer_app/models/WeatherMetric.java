package com.example.weather.producer_app.models;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class WeatherMetric {
    
    private String sensorId;
    private String location;
    private Double temperature;
    private Double humidity;
    private Double windSpeed;
    private Long timestamp;
}	
