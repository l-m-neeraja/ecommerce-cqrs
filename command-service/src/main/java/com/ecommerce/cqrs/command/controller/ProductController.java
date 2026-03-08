package com.ecommerce.cqrs.command.controller;

import com.ecommerce.cqrs.command.dto.CreateProductRequest;
import com.ecommerce.cqrs.command.entity.Product;
import com.ecommerce.cqrs.command.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createProduct(@RequestBody CreateProductRequest request) {
        Product product = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", product.getId(),
                "name", product.getName(),
                "category", product.getCategory(),
                "price", product.getPrice()
        ));
    }
}
