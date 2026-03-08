package com.ecommerce.cqrs.command.dto;

import java.util.List;

public record CreateOrderRequest(Integer customerId, List<OrderItemRequest> items) {}
