package com.ecommerce.cqrs.query;

import com.ecommerce.cqrs.query.service.InteractiveQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(com.ecommerce.cqrs.query.controller.AnalyticsController.class)
class AnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private InteractiveQueryService queryService;

    @Test
    void getProductSales_returns200() throws Exception {
        when(queryService.getProductSales(1L)).thenReturn(150.50);

        mockMvc.perform(get("/api/analytics/products/1/sales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(1))
                .andExpect(jsonPath("$.totalSales").value(150.50));
    }

    @Test
    void getCategoryRevenue_returns200() throws Exception {
        when(queryService.getCategoryRevenue("Electronics")).thenReturn(2500.0);

        mockMvc.perform(get("/api/analytics/categories/Electronics/revenue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("Electronics"))
                .andExpect(jsonPath("$.totalRevenue").value(2500.0));
    }

    @Test
    void getHourlySales_returns200() throws Exception {
        when(queryService.getHourlySales(any(), any())).thenReturn(List.of(
                new InteractiveQueryService.HourlySalesResult("2024-01-01T10:00:00Z", "2024-01-01T11:00:00Z", 100.0)
        ));

        mockMvc.perform(get("/api/analytics/hourly-sales")
                        .param("start", "2024-01-01T00:00:00Z")
                        .param("end", "2024-01-01T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].windowStart").exists())
                .andExpect(jsonPath("$[0].totalSales").value(100.0));
    }

    @Test
    void getTopology_returns200() throws Exception {
        when(queryService.getTopologyDescription()).thenReturn("Topologies:\nSub-topology: 0");

        mockMvc.perform(get("/api/analytics/topology"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Topologies")));
    }
}
