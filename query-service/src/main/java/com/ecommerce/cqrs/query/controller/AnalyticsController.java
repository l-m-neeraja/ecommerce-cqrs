package com.ecommerce.cqrs.query.controller;

import com.ecommerce.cqrs.query.service.InteractiveQueryService;
import com.ecommerce.cqrs.query.service.InteractiveQueryService.HourlySalesResult;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final InteractiveQueryService queryService;

    public AnalyticsController(InteractiveQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/products/{productId}/sales")
    public ResponseEntity<Map<String, Object>> getProductSales(@PathVariable Long productId) {
        double totalSales = queryService.getProductSales(productId);
        return ResponseEntity.ok(Map.of(
                "productId", productId,
                "totalSales", totalSales
        ));
    }

    @GetMapping("/categories/{categoryName}/revenue")
    public ResponseEntity<Map<String, Object>> getCategoryRevenue(@PathVariable String categoryName) {
        double totalRevenue = queryService.getCategoryRevenue(categoryName);
        return ResponseEntity.ok(Map.of(
                "category", categoryName,
                "totalRevenue", totalRevenue
        ));
    }

    @GetMapping("/hourly-sales")
    public ResponseEntity<List<HourlySalesResult>> getHourlySales(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end) {
        List<HourlySalesResult> results = queryService.getHourlySales(start, end);
        return ResponseEntity.ok(results.stream()
                .map(r -> new HourlySalesResult(r.windowStart(), r.windowEnd(), r.totalSales()))
                .toList());
    }

    @GetMapping("/topology")
    public ResponseEntity<String> getTopology() {
        String description = queryService.getTopologyDescription();
        return ResponseEntity.ok(description);
    }
}
