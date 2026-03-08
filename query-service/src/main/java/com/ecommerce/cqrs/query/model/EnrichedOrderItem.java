package com.ecommerce.cqrs.query.model;

public record EnrichedOrderItem(long productId, String category, double totalValue, long timestamp) {}
