package com.ecommerce.cqrs.command;

import com.ecommerce.cqrs.command.dto.CreateOrderRequest;
import com.ecommerce.cqrs.command.dto.OrderItemRequest;
import com.ecommerce.cqrs.command.dto.UpdateOrderStatusRequest;
import com.ecommerce.cqrs.command.entity.Order;
import com.ecommerce.cqrs.command.repository.OrderRepository;
import com.ecommerce.cqrs.command.service.EventPublisher;
import com.ecommerce.cqrs.command.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private EventPublisher eventPublisher;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, eventPublisher);
    }

    @Test
    void createOrder_savesAndPublishesOrderCreated() throws Exception {
        Order order = new Order(100, List.of(
                Map.of("productId", 1, "quantity", 2, "price", 10.5)
        ));
        order.setId(1L);
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        doNothing().when(eventPublisher).publishOrderEvent(eq("OrderCreated"), any(), any());

        CreateOrderRequest request = new CreateOrderRequest(100,
                List.of(new OrderItemRequest(1, 2, new BigDecimal("10.50"))));
        Order result = orderService.createOrder(request);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getCustomerId()).isEqualTo(100);
        assertThat(result.getStatus()).isEqualTo("CREATED");
        verify(eventPublisher).publishOrderEvent(eq("OrderCreated"), eq("1"), any());
    }

    @Test
    void updateOrderStatus_updatesAndPublishesOrderUpdated() throws Exception {
        Order order = new Order(100, List.of(Map.of("productId", 1, "quantity", 1, "price", 10.0)));
        order.setId(1L);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArgument(0));
        doNothing().when(eventPublisher).publishOrderEvent(eq("OrderUpdated"), any(), any());

        Order result = orderService.updateOrderStatus(1L, new UpdateOrderStatusRequest("PAID"));

        assertThat(result.getStatus()).isEqualTo("PAID");
        verify(eventPublisher).publishOrderEvent(eq("OrderUpdated"), eq("1"), argThat(payload ->
                "PAID".equals(payload.get("newStatus")) && 1L == ((Number) payload.get("orderId")).longValue()
        ));
    }

    @Test
    void updateOrderStatus_throwsWhenOrderNotFound() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.updateOrderStatus(999L, new UpdateOrderStatusRequest("PAID")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Order not found");
    }
}
