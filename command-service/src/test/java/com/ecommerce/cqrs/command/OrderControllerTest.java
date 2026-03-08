package com.ecommerce.cqrs.command;

import com.ecommerce.cqrs.command.controller.OrderController;
import com.ecommerce.cqrs.command.dto.CreateOrderRequest;
import com.ecommerce.cqrs.command.dto.OrderItemRequest;
import com.ecommerce.cqrs.command.dto.UpdateOrderStatusRequest;
import com.ecommerce.cqrs.command.entity.Order;
import com.ecommerce.cqrs.command.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderService orderService;

    @Test
    void createOrder_returns201() throws Exception {
        Order order = new Order(1, List.of(Map.of("productId", 1, "quantity", 2, "price", 10.5)));
        order.setId(1L);
        when(orderService.createOrder(any(CreateOrderRequest.class))).thenReturn(order);

        CreateOrderRequest request = new CreateOrderRequest(1,
                List.of(new OrderItemRequest(1, 2, new BigDecimal("10.50"))));
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.status").value("CREATED"));
    }

    @Test
    void updateOrderStatus_returns200() throws Exception {
        Order order = new Order(1, List.of(Map.of("productId", 1, "quantity", 1, "price", 10.0)));
        order.setId(1L);
        order.setStatus("PAID");
        when(orderService.updateOrderStatus(1L, any(UpdateOrderStatusRequest.class))).thenReturn(order);

        mockMvc.perform(put("/api/orders/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateOrderStatusRequest("PAID"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
    }
}
