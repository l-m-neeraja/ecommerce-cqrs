package com.ecommerce.cqrs.command.dto;

import java.math.BigDecimal;

public record OrderItemRequest(Integer productId, Integer quantity, BigDecimal price) {}
