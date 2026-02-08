package com.example.weather.consumer_app.services;

import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.aggregations.Aggregate;
import co.elastic.clients.elasticsearch._types.aggregations.Aggregation;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchAggregations;
import org.springframework.stereotype.Service;

import com.example.weather.consumer_app.models.WeatherMetric;
import com.example.weather.consumer_app.models.WeatherQueryRequest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchAggregation;

@Service
public class WeatherAnalyticsService {

    @Autowired
    private ElasticsearchOperations elasticsearchOperations;

    public Map<String, Map<String, Double>> getStats_(WeatherQueryRequest request) {
        // 1. Build the Filters
        Query boolQuery = Query.of(q -> q.bool(b -> {
            if (request.getSensorIds() != null && !request.getSensorIds().isEmpty()) {
                List<FieldValue> values = request.getSensorIds().stream()
                        .map(FieldValue::of)
                        .collect(Collectors.toList());
                b.filter(f -> f.terms(t -> t.field("sensorId").terms(v -> v.value(values))));
            }

            String fromVal = request.getFrom() != null ? request.getFrom() : "now-24h";
            String toVal = request.getTo() != null ? request.getTo() : "now";
            b.filter(f -> f.range(r -> r.date(d -> d.field("timestamp").gte(fromVal).lte(toVal))));
            return b;
        }));

        // 2. Fix for NativeQueryBuilder: Use singular .withAggregation in a loop
        NativeQueryBuilder queryBuilder = NativeQuery.builder()
                .withQuery(boolQuery)
                .withMaxResults(0);

        for (String metric : request.getMetrics()) {
            queryBuilder.withAggregation(metric + "_stats", buildAggregation(request.getStatistic(), metric));
        }

        SearchHits<WeatherMetric> searchHits = elasticsearchOperations.search(queryBuilder.build(), WeatherMetric.class);
        
        return extractResults(searchHits, request.getMetrics());
    }
    
    public Map<String, Map<String, Double>> getStats(WeatherQueryRequest request) {
        // 1. Build the Filters 
        Query boolQuery = Query.of(q -> q.bool(b -> {
            if (request.getSensorIds() != null && !request.getSensorIds().isEmpty()) {
                List<FieldValue> values = request.getSensorIds().stream()
                        .map(FieldValue::of)
                        .collect(Collectors.toList());
                b.filter(f -> f.terms(t -> t.field("sensorId").terms(v -> v.value(values))));
            }

            String fromVal = request.getFrom() != null ? request.getFrom() : "now-24h";
            String toVal = request.getTo() != null ? request.getTo() : "now";
            b.filter(f -> f.range(r -> r.date(d -> d.field("timestamp").gte(fromVal).lte(toVal))));
            return b;
        }));

        // 2. Prepare the sub-aggregations (The Math)
        Map<String, Aggregation> subAggs = new HashMap<>();
        for (String metric : request.getMetrics()) {
            subAggs.put(metric + "_stats", buildAggregation(request.getStatistic(), metric));
        }

        // 3. Create the Top-Level "sensors_bucket" (The Grouping)
        Aggregation sensorGroupAgg = Aggregation.of(a -> a
            .terms(t -> t.field("sensorId").size(100)) // Adjust size based on expected sensor count
            .aggregations(subAggs) // Nest the metrics math inside the sensor buckets
        );

        // 4. Build the Native Query
        NativeQuery query = NativeQuery.builder()
                .withQuery(boolQuery)
                .withAggregation("sensors_bucket", sensorGroupAgg)
                .withMaxResults(0) // We only care about aggregation results, not hits
                .build();

        SearchHits<WeatherMetric> searchHits = elasticsearchOperations.search(query, WeatherMetric.class);
        
        // 5. Use the bucket-specific extraction method
        return extractResults(searchHits, request.getMetrics());
    }

    private Aggregation buildAggregation(String statType, String field) {
        return switch (statType.toLowerCase()) {
            case "avg" -> Aggregation.of(a -> a.avg(v -> v.field(field)));
            case "max" -> Aggregation.of(a -> a.max(v -> v.field(field)));
            case "min" -> Aggregation.of(a -> a.min(v -> v.field(field)));
            case "sum" -> Aggregation.of(a -> a.sum(v -> v.field(field)));
            default -> throw new IllegalArgumentException("Unknown statistic: " + statType);
        };
    }
    
    private Map<String, Map<String, Double>> extractResults(SearchHits<WeatherMetric> hits, List<String> metrics) {
        Map<String, Map<String, Double>> finalResults = new HashMap<>();
        System.out.println("Total Hits: " + hits.getTotalHits());
        if (hits.getAggregations() instanceof ElasticsearchAggregations) {
            // 1. Get the "sensors_bucket" wrapper
        	ElasticsearchAggregations container = (ElasticsearchAggregations) hits.getAggregations();
            ElasticsearchAggregation wrapper = container.get("sensors_bucket");
            
            if (wrapper != null) {
                // 2. Convert the raw aggregate to a String Terms Aggregate (sterms)
                // This matches the "buckets": [...] part of your JSON
                var termsAggregate = wrapper.aggregation().getAggregate().sterms();

                for (var bucket : termsAggregate.buckets().array()) {
                    // This is "SN-001"
                    String sensorId = bucket.key().stringValue(); 
                    Map<String, Double> sensorStats = new HashMap<>();

                    // 3. Look INSIDE the bucket for the metric math
                    for (String metric : metrics) {
                        String aggName = metric + "_stats";
                        Aggregate subAgg = bucket.aggregations().get(aggName);
                        
                        if (subAgg != null) {
                            sensorStats.put(metric, getAggregateValue(subAgg));
                        }
                    }
                    finalResults.put(sensorId, sensorStats);
                }
            }
        }
        return finalResults;
    }

    private Double getAggregateValue(Aggregate aggregate) {
        // Double-check extraction based on the specific aggregate type
        if (aggregate.isAvg()) return aggregate.avg().value();
        if (aggregate.isMax()) return aggregate.max().value();
        if (aggregate.isMin()) return aggregate.min().value();
        if (aggregate.isSum()) return aggregate.sum().value();
        return 0.0;
    }
}