package com.ecommerce.cqrs.query.service;

import com.ecommerce.cqrs.query.config.TopologyDescriptionProvider;
import com.ecommerce.cqrs.query.stream.AnalyticsTopology;
import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyKeyValueStore;
import org.apache.kafka.streams.state.ReadOnlyWindowStore;
import org.apache.kafka.streams.state.WindowStoreIterator;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class InteractiveQueryService {

    private final StreamsBuilderFactoryBean streamsBuilderFactoryBean;
    private final TopologyDescriptionProvider topologyDescriptionProvider;

    public InteractiveQueryService(StreamsBuilderFactoryBean streamsBuilderFactoryBean,
                                   TopologyDescriptionProvider topologyDescriptionProvider) {
        this.streamsBuilderFactoryBean = streamsBuilderFactoryBean;
        this.topologyDescriptionProvider = topologyDescriptionProvider;
    }

    public Double getProductSales(Long productId) {
        ReadOnlyKeyValueStore<String, Double> store = getProductSalesStore();
        if (store == null) return 0.0;
        Double value = store.get(String.valueOf(productId));
        return value != null ? value : 0.0;
    }

    public Double getCategoryRevenue(String category) {
        ReadOnlyKeyValueStore<String, Double> store = getCategoryRevenueStore();
        if (store == null) return 0.0;
        Double value = store.get(category);
        return value != null ? value : 0.0;
    }

    public List<HourlySalesResult> getHourlySales(Instant start, Instant end) {
        ReadOnlyWindowStore<String, Double> store = getHourlySalesStore();
        if (store == null) return List.of();

        List<HourlySalesResult> results = new ArrayList<>();
        try (WindowStoreIterator<Double> iterator = store.fetch("hourly", start, end)) {
            while (iterator.hasNext()) {
                var next = iterator.next();
                var window = next.key.window();
                String windowStart = Instant.ofEpochMilli(window.start()).toString();
                String windowEnd = Instant.ofEpochMilli(window.end()).toString();
                results.add(new HourlySalesResult(windowStart, windowEnd, next.value != null ? next.value : 0.0));
            }
        }
        return results;
    }

    public String getTopologyDescription() {
        try {
            return topologyDescriptionProvider.getDescription();
        } catch (Exception e) {
            KafkaStreams streams = getKafkaStreams();
            return streams != null ? streams.toString() : "Streams not yet initialized";
        }
    }

    private KafkaStreams getKafkaStreams() {
        StreamsBuilderFactoryBean factory = streamsBuilderFactoryBean;
        return factory != null ? factory.getKafkaStreams() : null;
    }

    private ReadOnlyKeyValueStore<String, Double> getProductSalesStore() {
        KafkaStreams streams = getKafkaStreams();
        if (streams == null || streams.state() != KafkaStreams.State.RUNNING) {
            return null;
        }
        try {
            return streams.store(
                    StoreQueryParameters.fromNameAndType(AnalyticsTopology.PRODUCT_SALES_STORE,
                            QueryableStoreTypes.keyValueStore()));
        } catch (Exception e) {
            return null;
        }
    }

    private ReadOnlyKeyValueStore<String, Double> getCategoryRevenueStore() {
        KafkaStreams streams = getKafkaStreams();
        if (streams == null || streams.state() != KafkaStreams.State.RUNNING) {
            return null;
        }
        try {
            return streams.store(
                    StoreQueryParameters.fromNameAndType(AnalyticsTopology.CATEGORY_REVENUE_STORE,
                            QueryableStoreTypes.keyValueStore()));
        } catch (Exception e) {
            return null;
        }
    }

    private ReadOnlyWindowStore<String, Double> getHourlySalesStore() {
        KafkaStreams streams = getKafkaStreams();
        if (streams == null || streams.state() != KafkaStreams.State.RUNNING) {
            return null;
        }
        try {
            return streams.store(
                    StoreQueryParameters.fromNameAndType(AnalyticsTopology.HOURLY_SALES_STORE,
                            QueryableStoreTypes.windowStore()));
        } catch (Exception e) {
            return null;
        }
    }

    public record HourlySalesResult(String windowStart, String windowEnd, double totalSales) {}
}
