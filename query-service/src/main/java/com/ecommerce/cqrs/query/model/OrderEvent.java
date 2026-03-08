package com.ecommerce.cqrs.query.model;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

public record OrderEvent(String eventType, Map<String, Object> payload) {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getItems() {
        Object items = payload.get("items");
        if (items instanceof List) {
            return (List<Map<String, Object>>) items;
        }
        return List.of();
    }

    public Long getTimestamp() {
        return System.currentTimeMillis();
    }
}
