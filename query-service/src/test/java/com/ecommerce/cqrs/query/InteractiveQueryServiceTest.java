package com.ecommerce.cqrs.query;

import com.ecommerce.cqrs.query.config.TopologyDescriptionProvider;
import com.ecommerce.cqrs.query.service.InteractiveQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InteractiveQueryServiceTest {

    @Mock
    private StreamsBuilderFactoryBean streamsBuilderFactoryBean;

    @Mock
    private TopologyDescriptionProvider topologyDescriptionProvider;

    private InteractiveQueryService queryService;

    @BeforeEach
    void setUp() {
        queryService = new InteractiveQueryService(streamsBuilderFactoryBean, topologyDescriptionProvider);
    }

    @Test
    void getProductSales_returnsZeroWhenStoreUnavailable() {
        when(streamsBuilderFactoryBean.getKafkaStreams()).thenReturn(null);
        double result = queryService.getProductSales(1L);
        assertThat(result).isEqualTo(0.0);
    }

    @Test
    void getCategoryRevenue_returnsZeroWhenStoreUnavailable() {
        when(streamsBuilderFactoryBean.getKafkaStreams()).thenReturn(null);
        double result = queryService.getCategoryRevenue("Electronics");
        assertThat(result).isEqualTo(0.0);
    }

    @Test
    void getHourlySales_returnsEmptyWhenStoreUnavailable() {
        when(streamsBuilderFactoryBean.getKafkaStreams()).thenReturn(null);
        List<InteractiveQueryService.HourlySalesResult> result = queryService.getHourlySales(
                Instant.now().minusSeconds(3600), Instant.now());
        assertThat(result).isEmpty();
    }

    @Test
    void getTopologyDescription_returnsFromProvider() {
        when(topologyDescriptionProvider.getDescription()).thenReturn("Topologies:\nSub-topology: 0");
        String result = queryService.getTopologyDescription();
        assertThat(result).contains("Topologies").contains("Sub-topology");
    }
}
