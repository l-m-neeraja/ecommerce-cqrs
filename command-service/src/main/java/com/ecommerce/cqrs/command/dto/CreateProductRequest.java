package com.ecommerce.cqrs.command.dto;

import java.math.BigDecimal;

public record CreateProductRequest(String name, String category, BigDecimal price) {}
