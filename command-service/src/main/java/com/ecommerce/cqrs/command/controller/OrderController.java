package com.ecommerce.cqrs.command.controller;

import com.ecommerce.cqrs.command.dto.CreateOrderRequest;
import com.ecommerce.cqrs.command.dto.UpdateOrderStatusRequest;
import com.ecommerce.cqrs.command.entity.Order;
import com.ecommerce.cqrs.command.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody CreateOrderRequest request) {
        Order order = orderService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(order));
    }

    @PutMapping("/{orderId}/status")
    public ResponseEntity<Map<String, Object>> updateOrderStatus(
            @PathVariable Long orderId,
            @RequestBody UpdateOrderStatusRequest request) {
        Order order = orderService.updateOrderStatus(orderId, request);
        return ResponseEntity.ok(toResponse(order));
    }

    private Map<String, Object> toResponse(Order order) {
        Map<String, Object> response = new HashMap<>();
        response.put("id", order.getId());
        response.put("customerId", order.getCustomerId());
        response.put("status", order.getStatus());
        response.put("items", order.getItems());
        return response;
    }
}
