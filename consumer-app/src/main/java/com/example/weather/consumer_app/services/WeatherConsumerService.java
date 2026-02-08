package com.example.weather.consumer_app.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.example.weather.consumer_app.models.WeatherMetric;
import com.example.weather.consumer_app.repositories.WeatherRepository;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class WeatherConsumerService {

    @Autowired
    private WeatherRepository repository;

    @KafkaListener(topics = "weather", groupId = "weather-group")
    public void consume(WeatherMetric metric) {
        log.info("Received metric from Kafka: {}", metric);
        repository.save(metric);
        log.info("Saved to Elasticsearch!");
    }
}
