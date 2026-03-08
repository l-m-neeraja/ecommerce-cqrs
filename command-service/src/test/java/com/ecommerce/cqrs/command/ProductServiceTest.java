package com.ecommerce.cqrs.command;

import com.ecommerce.cqrs.command.dto.CreateProductRequest;
import com.ecommerce.cqrs.command.entity.Product;
import com.ecommerce.cqrs.command.repository.ProductRepository;
import com.ecommerce.cqrs.command.service.EventPublisher;
import com.ecommerce.cqrs.command.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private EventPublisher eventPublisher;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository, eventPublisher);
    }

    @Test
    void createProduct_savesAndPublishesEvent() throws Exception {
        Product product = new Product("Widget", "Electronics", new BigDecimal("29.99"));
        product.setId(1L);
        when(productRepository.save(any(Product.class))).thenReturn(product);
        doNothing().when(eventPublisher).publishProductCreated(any());

        CreateProductRequest request = new CreateProductRequest("Widget", "Electronics", new BigDecimal("29.99"));
        Product result = productService.createProduct(request);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Widget");
        assertThat(result.getCategory()).isEqualTo("Electronics");
        assertThat(result.getPrice()).isEqualByComparingTo("29.99");

        verify(eventPublisher).publishProductCreated(argThat(map ->
                "ProductCreated".equals(map.get("eventType")) &&
                        map.get("payload") != null
        ));
    }
}
