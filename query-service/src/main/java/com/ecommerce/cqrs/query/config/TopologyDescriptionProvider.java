package com.ecommerce.cqrs.query.config;

import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.Topology;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
public class TopologyDescriptionProvider {

    private final StreamsBuilder streamsBuilder;
    private String cachedDescription;

    @Autowired
    public TopologyDescriptionProvider(@Lazy StreamsBuilder streamsBuilder) {
        this.streamsBuilder = streamsBuilder;
    }

    public String getDescription() {
        if (cachedDescription == null) {
            Topology topology = streamsBuilder.build();
            cachedDescription = topology.describe().toString();
        }
        return cachedDescription;
    }
}
