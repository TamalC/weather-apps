package com.example.weather.consumer_app.models;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.DateFormat;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import lombok.Data;

@Data
@Document(indexName = "weather_metrics")
public class WeatherMetric {

	@Id
    private String id;
	
    @Field(type = FieldType.Keyword)
    private String sensorId;

    // Use Keyword for exact matches and aggregations
    @Field(type = FieldType.Keyword)
    private String location;

    @Field(type = FieldType.Double)
    private Double temperature;

    @Field(type = FieldType.Double)
    private Double humidity;

    @Field(type = FieldType.Double)
    private Double windSpeed;

    // Map the Long to an actual Date type in ES
    @Field(type = FieldType.Date, format = DateFormat.epoch_millis)
    private Long timestamp;
}
