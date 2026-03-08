package com.ecommerce.cqrs.command;

import com.ecommerce.cqrs.command.controller.ProductController;
import com.ecommerce.cqrs.command.dto.CreateProductRequest;
import com.ecommerce.cqrs.command.entity.Product;
import com.ecommerce.cqrs.command.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    @Test
    void createProduct_returns201() throws Exception {
        Product product = new Product("Test Product", "Category", new BigDecimal("19.99"));
        product.setId(1L);
        when(productService.createProduct(any(CreateProductRequest.class))).thenReturn(product);

        CreateProductRequest request = new CreateProductRequest("Test Product", "Category", new BigDecimal("19.99"));
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test Product"))
                .andExpect(jsonPath("$.category").value("Category"))
                .andExpect(jsonPath("$.price").value(19.99));
    }
}
