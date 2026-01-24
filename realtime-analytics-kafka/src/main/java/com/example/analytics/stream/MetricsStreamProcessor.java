package com.example.analytics.stream;

import com.example.analytics.model.AggregatedMetric;
import com.example.analytics.model.Metric;
import com.example.analytics.model.MetricAggregation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Kafka Streams processor for real-time metric aggregation.
 * Computes per-minute aggregations (count, sum, avg, min, max) per metric.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MetricsStreamProcessor {

        private final Serde<Metric> metricSerde;
        private final Serde<MetricAggregation> metricAggregationSerde;
        private final Serde<AggregatedMetric> aggregatedMetricSerde;

        @Value("${app.kafka.topics.metrics-raw}")
        private String metricsRawTopic;

        @Value("${app.kafka.topics.metrics-aggregated}")
        private String metricsAggregatedTopic;

        @Autowired
        public void buildPipeline(StreamsBuilder streamsBuilder) {
                log.info("Building Kafka Streams topology for metrics aggregation");

                // Consume from metrics-raw topic
                KStream<String, Metric> metricsStream = streamsBuilder.stream(
                                metricsRawTopic,
                                Consumed.with(Serdes.String(), metricSerde));

                // Group by metric name and aggregate in 1-minute windows
                TimeWindowedKStream<String, Metric> windowedStream = metricsStream
                                .peek((key, value) -> log.debug("Processing metric: {} = {}", key, value.getValue()))
                                .groupByKey(Grouped.with(Serdes.String(), metricSerde))
                                .windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofMinutes(1)));

                // Aggregate metrics within each window
                KTable<Windowed<String>, MetricAggregation> aggregatedTable = windowedStream
                                .aggregate(
                                                MetricAggregation::new,
                                                (key, metric, aggregation) -> aggregation.add(metric),
                                                Materialized.with(Serdes.String(), metricAggregationSerde));

                // Convert to AggregatedMetric and send to output topic
                KStream<String, AggregatedMetric> resultStream = aggregatedTable
                                .toStream()
                                .map((Windowed<String> windowedKey, MetricAggregation aggregation) -> {
                                        AggregatedMetric result = AggregatedMetric.builder()
                                                        .metricName(aggregation.getMetricName())
                                                        .type(aggregation.getType())
                                                        .source(aggregation.getSource())
                                                        .count(aggregation.getCount())
                                                        .sum(aggregation.getSum())
                                                        .avg(aggregation.getAvg())
                                                        .min(aggregation.getMin())
                                                        .max(aggregation.getMax())
                                                        .windowStart(Instant.ofEpochMilli(windowedKey.window().start()))
                                                        .windowEnd(Instant.ofEpochMilli(windowedKey.window().end()))
                                                        .build();

                                        log.info("Aggregated metric: {} - count={}, avg={}, min={}, max={}",
                                                        result.getMetricName(), result.getCount(), result.getAvg(),
                                                        result.getMin(), result.getMax());

                                        return new KeyValue<>(windowedKey.key(), result);
                                });

                resultStream.to(metricsAggregatedTopic, Produced.with(Serdes.String(), aggregatedMetricSerde));

                log.info("Kafka Streams topology built successfully");
        }
}
