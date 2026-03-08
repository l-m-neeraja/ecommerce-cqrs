package com.ecommerce.cqrs.command.service;

import com.ecommerce.cqrs.command.dto.CreateOrderRequest;
import com.ecommerce.cqrs.command.dto.OrderItemRequest;
import com.ecommerce.cqrs.command.dto.UpdateOrderStatusRequest;
import com.ecommerce.cqrs.command.entity.Order;
import com.ecommerce.cqrs.command.repository.OrderRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final EventPublisher eventPublisher;

    public OrderService(OrderRepository orderRepository, EventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        List<Map<String, Object>> items = request.items().stream()
                .map(item -> Map.<String, Object>of(
                        "productId", item.productId(),
                        "quantity", item.quantity(),
                        "price", item.price().doubleValue()
                ))
                .collect(Collectors.toList());

        Order order = new Order(request.customerId(), items);
        order = orderRepository.save(order);

        Map<String, Object> payload = buildOrderPayload(order);
        try {
            eventPublisher.publishOrderEvent("OrderCreated", String.valueOf(order.getId()), payload);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to publish OrderCreated event", e);
        }

        return order;
    }

    @Transactional
    public Order updateOrderStatus(Long orderId, UpdateOrderStatusRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

        order.setStatus(request.status());
        order = orderRepository.save(order);

        Map<String, Object> payload = Map.of(
                "orderId", order.getId(),
                "newStatus", order.getStatus()
        );
        try {
            eventPublisher.publishOrderEvent("OrderUpdated", String.valueOf(order.getId()), payload);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to publish OrderUpdated event", e);
        }

        return order;
    }

    private Map<String, Object> buildOrderPayload(Order order) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> item : order.getItems()) {
            items.add(Map.copyOf(item));
        }
        return Map.of(
                "id", order.getId(),
                "customerId", order.getCustomerId(),
                "status", order.getStatus(),
                "items", items
        );
    }
}
