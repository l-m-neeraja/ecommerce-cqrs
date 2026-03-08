package com.ecommerce.cqrs.command;

import com.ecommerce.cqrs.command.service.EventPublisher;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EventPublisherTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private EventPublisher eventPublisher;

    @BeforeEach
    void setUp() {
        eventPublisher = new EventPublisher(kafkaTemplate, new com.fasterxml.jackson.databind.ObjectMapper(),
                "product-events", "order-events");
    }

    @Test
    void publishProductCreated_sendsCorrectKeyAndValue() throws JsonProcessingException {
        Map<String, Object> event = Map.of(
                "eventType", "ProductCreated",
                "payload", Map.of("id", 1, "name", "Test", "category", "Cat", "price", 10.0)
        );

        eventPublisher.publishProductCreated(event);

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> valueCaptor = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("product-events"), keyCaptor.capture(), valueCaptor.capture());
        assertThat(keyCaptor.getValue()).isEqualTo("1");
        assertThat(valueCaptor.getValue()).contains("ProductCreated").contains("Test");
    }
}
