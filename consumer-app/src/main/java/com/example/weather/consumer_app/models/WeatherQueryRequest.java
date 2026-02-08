package com.example.weather.consumer_app.models;

import java.util.List;

import lombok.Data;

@Data
public class WeatherQueryRequest {
    private List<String> sensorIds;
    private List<String> metrics;
    private String statistic;
    private String from; // String for "now-7d" etc.
    private String to;   // String for "now"
}
