package com.ecommerce.cqrs.query.stream;

import com.ecommerce.cqrs.query.model.EnrichedOrderItem;
import com.ecommerce.cqrs.query.model.OrderEvent;
import com.ecommerce.cqrs.query.model.OrderItem;
import com.ecommerce.cqrs.query.model.ProductInfo;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.state.KeyValueStore;
import org.apache.kafka.streams.state.WindowStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.support.serializer.JsonSerde;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Configuration
@EnableKafkaStreams
public class AnalyticsTopology {

    public static final String PRODUCT_SALES_STORE = "product-sales-store";
    public static final String CATEGORY_REVENUE_STORE = "category-revenue-store";
    public static final String HOURLY_SALES_STORE = "hourly-sales-store";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Value("${product.events.topic}")
    private String productEventsTopic;

    @Value("${order.events.topic}")
    private String orderEventsTopic;

    @Bean
    public KStream<String, String> buildTopology(StreamsBuilder streamsBuilder) {
        JsonSerde<EnrichedOrderItem> enrichedItemSerde = new JsonSerde<>(EnrichedOrderItem.class, MAPPER);
        JsonSerde<ProductInfo> productSerde = new JsonSerde<>(ProductInfo.class, MAPPER);

        // Product KTable from product-events
        KTable<String, ProductInfo> products = streamsBuilder
                .stream(productEventsTopic, Consumed.with(Serdes.String(), Serdes.String()))
                .filter((key, value) -> value != null && !value.isEmpty())
                .mapValues(this::parseProductEvent)
                .filter((key, value) -> value != null)
                .toTable(Materialized.as("products-table")
                        .withKeySerde(Serdes.String())
                        .withValueSerde(productSerde));

        // Order events stream
        KStream<String, String> orderEvents = streamsBuilder
                .stream(orderEventsTopic, Consumed.with(Serdes.String(), Serdes.String()));

        // Process OrderCreated events - flatMap to items keyed by productId
        KStream<String, EnrichedOrderItem> orderItems = orderEvents
                .filter((key, value) -> value != null)
                .flatMap((orderId, value) -> {
                    try {
                        Map<String, Object> event = MAPPER.readValue(value, new TypeReference<>() {});
                        String eventType = (String) event.get("eventType");
                        if (!"OrderCreated".equals(eventType)) {
                            return List.<KeyValue<String, EnrichedOrderItem>>of();
                        }
                        @SuppressWarnings("unchecked")
                        Map<String, Object> payload = (Map<String, Object>) event.get("payload");
                        OrderEvent orderEvent = new OrderEvent(eventType, payload);
                        return orderEvent.getItems().stream()
                                .map(itemMap -> {
                                    OrderItem item = OrderItem.fromMap(itemMap);
                                    return KeyValue.<String, EnrichedOrderItem>pair(
                                            String.valueOf(item.productId()),
                                            new EnrichedOrderItem(item.productId(), null, item.getTotalValue(), orderEvent.getTimestamp())
                                    );
                                })
                                .toList();
                    } catch (Exception e) {
                        return List.<KeyValue<String, EnrichedOrderItem>>of();
                    }
                });

        // Join with products to enrich with category
        KStream<String, EnrichedOrderItem> enrichedItems = orderItems
                .leftJoin(products,
                        (item, product) -> product != null
                                ? new EnrichedOrderItem(item.productId(), product.category(), item.totalValue(), item.timestamp())
                                : new EnrichedOrderItem(item.productId(), "UNKNOWN", item.totalValue(), item.timestamp()),
                        Joined.with(Serdes.String(), enrichedItemSerde, productSerde))
                .filter((key, value) -> value != null);

        // Product sales aggregation
        enrichedItems
                .groupBy((key, value) -> String.valueOf(value.productId()),
                        Grouped.with(Serdes.String(), enrichedItemSerde))
                .aggregate(
                        () -> 0.0,
                        (key, value, aggregate) -> aggregate + value.totalValue(),
                        Materialized.<String, Double, KeyValueStore<org.apache.kafka.common.utils.Bytes, byte[]>>as(PRODUCT_SALES_STORE)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(Serdes.Double())
                );

        // Category revenue aggregation
        enrichedItems
                .filter((key, value) -> value.category() != null && !"UNKNOWN".equals(value.category()))
                .groupBy((key, value) -> value.category(),
                        Grouped.with(Serdes.String(), enrichedItemSerde))
                .aggregate(
                        () -> 0.0,
                        (key, value, aggregate) -> aggregate + value.totalValue(),
                        Materialized.<String, Double, KeyValueStore<org.apache.kafka.common.utils.Bytes, byte[]>>as(CATEGORY_REVENUE_STORE)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(Serdes.Double())
                );

        // Hourly sales - 1-hour tumbling window with 10 min grace period
        TimeWindows windows = TimeWindows.ofSizeWithNoGrace(Duration.ofHours(1))
                .advanceBy(Duration.ofHours(1))
                .grace(Duration.ofMinutes(10));

        enrichedItems
                .selectKey((key, value) -> "hourly")
                .groupByKey(Grouped.with(Serdes.String(), enrichedItemSerde))
                .windowedBy(windows)
                .aggregate(
                        () -> 0.0,
                        (key, value, aggregate) -> aggregate + value.totalValue(),
                        Materialized.<String, Double, WindowStore<org.apache.kafka.common.utils.Bytes, byte[]>>as(HOURLY_SALES_STORE)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(Serdes.Double())
                );

        return orderEvents;
    }

    private ProductInfo parseProductEvent(String value) {
        try {
            Map<String, Object> event = MAPPER.readValue(value, new TypeReference<>() {});
            if (!"ProductCreated".equals(event.get("eventType"))) {
                return null;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) event.get("payload");
            return ProductInfo.fromMap(payload);
        } catch (Exception e) {
            return null;
        }
    }
}
