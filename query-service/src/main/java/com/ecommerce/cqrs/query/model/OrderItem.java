package com.ecommerce.cqrs.query.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderItem(Integer productId, Integer quantity, Double price) {

    public static OrderItem fromMap(Map<String, Object> m) {
        Integer productId = ((Number) m.get("productId")).intValue();
        Integer quantity = ((Number) m.get("quantity")).intValue();
        Double price = ((Number) m.get("price")).doubleValue();
        return new OrderItem(productId, quantity, price);
    }

    public double getTotalValue() {
        return quantity * price;
    }
}
