package com.example.weather.consumer_app.repositories;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import com.example.weather.consumer_app.models.WeatherMetric;

@Repository
public interface WeatherRepository extends ElasticsearchRepository<WeatherMetric, String> {
}