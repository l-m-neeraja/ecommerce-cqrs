package com.ecommerce.cqrs.query.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductInfo(Long id, String name, String category, Double price) {

    public static ProductInfo fromMap(Map<String, Object> m) {
        Long id = ((Number) m.get("id")).longValue();
        String name = (String) m.get("name");
        String category = (String) m.get("category");
        Double price = ((Number) m.get("price")).doubleValue();
        return new ProductInfo(id, name, category, price);
    }
}
