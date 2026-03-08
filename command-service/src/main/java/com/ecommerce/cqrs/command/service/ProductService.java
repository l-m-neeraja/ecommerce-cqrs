package com.ecommerce.cqrs.command.service;

import com.ecommerce.cqrs.command.dto.CreateProductRequest;
import com.ecommerce.cqrs.command.entity.Product;
import com.ecommerce.cqrs.command.repository.ProductRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final EventPublisher eventPublisher;

    public ProductService(ProductRepository productRepository, EventPublisher eventPublisher) {
        this.productRepository = productRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Product createProduct(CreateProductRequest request) {
        Product product = new Product(request.name(), request.category(), request.price());
        product = productRepository.save(product);

        Map<String, Object> payload = Map.of(
                "id", product.getId(),
                "name", product.getName(),
                "category", product.getCategory(),
                "price", product.getPrice().doubleValue()
        );
        Map<String, Object> event = Map.of(
                "eventType", "ProductCreated",
                "payload", payload
        );

        try {
            eventPublisher.publishProductCreated(event);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to publish ProductCreated event", e);
        }

        return product;
    }
}
