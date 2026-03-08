package com.ecommerce.cqrs.command.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class EventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String productEventsTopic;
    private final String orderEventsTopic;

    public EventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                          ObjectMapper objectMapper,
                          @Value("${product.events.topic}") String productEventsTopic,
                          @Value("${order.events.topic}") String orderEventsTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.productEventsTopic = productEventsTopic;
        this.orderEventsTopic = orderEventsTopic;
    }

    public void publishProductCreated(Map<String, Object> event) throws JsonProcessingException {
        String payload = objectMapper.writeValueAsString(event);
        @SuppressWarnings("unchecked")
        Map<String, Object> eventPayload = (Map<String, Object>) event.get("payload");
        String productId = String.valueOf(eventPayload.get("id"));
        kafkaTemplate.send(productEventsTopic, productId, payload);
    }

    public void publishOrderEvent(String eventType, String orderId, Map<String, Object> payload) throws JsonProcessingException {
        Map<String, Object> event = Map.of(
                "eventType", eventType,
                "payload", payload
        );
        String value = objectMapper.writeValueAsString(event);
        kafkaTemplate.send(orderEventsTopic, orderId, value);
    }
}
