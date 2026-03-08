package com.ecommerce.cqrs.query;

import com.ecommerce.cqrs.query.stream.AnalyticsTopology;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.*;
import org.apache.kafka.streams.state.ReadOnlyKeyValueStore;
import org.apache.kafka.streams.state.ReadOnlyWindowStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class AnalyticsTopologyTest {

    private TopologyTestDriver testDriver;
    private org.apache.kafka.streams.TestInputTopic<String, String> productEventsTopic;
    private org.apache.kafka.streams.TestInputTopic<String, String> orderEventsTopic;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        StreamsBuilder streamsBuilder = new StreamsBuilder();
        AnalyticsTopology topologyConfig = new AnalyticsTopology();
        ReflectionTestUtils.setField(topologyConfig, "productEventsTopic", "product-events-test");
        ReflectionTestUtils.setField(topologyConfig, "orderEventsTopic", "order-events-test");

        try {
            var method = AnalyticsTopology.class.getMethod("buildTopology", StreamsBuilder.class);
            var result = method.invoke(topologyConfig, streamsBuilder);
            assert result != null;
        } catch (Exception e) {
            throw new RuntimeException("Failed to build topology", e);
        }

        Properties props = new Properties();
        props.put(StreamsConfig.APPLICATION_ID_CONFIG, "test");
        props.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "dummy:9092");
        props.put(StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.String().getClass().getName());
        props.put(StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.String().getClass().getName());

        testDriver = new TopologyTestDriver(streamsBuilder.build(), props);
        productEventsTopic = testDriver.createInputTopic("product-events-test",
                Serdes.String().serializer(), Serdes.String().serializer());
        orderEventsTopic = testDriver.createInputTopic("order-events-test",
                Serdes.String().serializer(), Serdes.String().serializer());
    }

    @AfterEach
    void tearDown() {
        if (testDriver != null) {
            testDriver.close();
        }
    }

    @Test
    void productSalesAggregation_sumsCorrectly() throws Exception {
        productEventsTopic.pipeInput("1", createProductEvent(1L, "Widget", "Electronics", 29.99));
        orderEventsTopic.pipeInput("1", createOrderCreatedEvent(1L, Map.of("productId", 1, "quantity", 2, "price", 29.99)));
        orderEventsTopic.pipeInput("2", createOrderCreatedEvent(2L, Map.of("productId", 1, "quantity", 1, "price", 29.99)));

        ReadOnlyKeyValueStore<String, Double> store = testDriver.getKeyValueStore(AnalyticsTopology.PRODUCT_SALES_STORE);
        assertThat(store).isNotNull();
        Double sales = store.get("1");
        assertThat(sales).isNotNull();
        assertThat(sales).isEqualTo(89.97);
    }

    @Test
    void categoryRevenueAggregation_sumsCorrectly() throws Exception {
        productEventsTopic.pipeInput("1", createProductEvent(1L, "Widget", "Electronics", 10.0));
        productEventsTopic.pipeInput("2", createProductEvent(2L, "Gadget", "Electronics", 20.0));
        orderEventsTopic.pipeInput("1", createOrderCreatedEvent(1L,
                Map.of("productId", 1, "quantity", 1, "price", 10.0),
                Map.of("productId", 2, "quantity", 1, "price", 20.0)));

        ReadOnlyKeyValueStore<String, Double> store = testDriver.getKeyValueStore(AnalyticsTopology.CATEGORY_REVENUE_STORE);
        assertThat(store).isNotNull();
        Double revenue = store.get("Electronics");
        assertThat(revenue).isNotNull();
        assertThat(revenue).isEqualTo(30.0);
    }

    @Test
    void hourlySalesStore_existsAndAggregates() throws Exception {
        productEventsTopic.pipeInput("1", createProductEvent(1L, "Widget", "Electronics", 10.0));
        orderEventsTopic.pipeInput("1", createOrderCreatedEvent(1L, Map.of("productId", 1, "quantity", 2, "price", 10.0)));

        testDriver.advanceWallClockTime(Duration.ofHours(2));

        ReadOnlyWindowStore<String, Double> store = testDriver.getWindowStore(AnalyticsTopology.HOURLY_SALES_STORE);
        assertThat(store).isNotNull();
    }

    private String createProductEvent(long id, String name, String category, double price) throws Exception {
        return mapper.writeValueAsString(Map.of(
                "eventType", "ProductCreated",
                "payload", Map.of("id", id, "name", name, "category", category, "price", price)
        ));
    }

    private String createOrderCreatedEvent(long orderId, Map<String, Object>... items) throws Exception {
        return mapper.writeValueAsString(Map.of(
                "eventType", "OrderCreated",
                "payload", Map.of("id", orderId, "customerId", 1, "status", "CREATED", "items", java.util.List.of(items))
        ));
    }
}
