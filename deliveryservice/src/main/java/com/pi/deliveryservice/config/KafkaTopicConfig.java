package com.pi.deliveryservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    public static final String DELIVERY_EVENTS_TOPIC = "delivery-events";

    @Bean
    public NewTopic deliveryEventsTopic() {
        return TopicBuilder.name(DELIVERY_EVENTS_TOPIC).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic deliverySetupRequestsTopic() {
        return TopicBuilder.name("delivery-setup-requests").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic deliverySetupResultsTopic() {
        return TopicBuilder.name("delivery-setup-results").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic courierAssignmentRequestsTopic() {
        return TopicBuilder.name("courier-assignment-requests").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic courierAssignmentResultsTopic() {
        return TopicBuilder.name("courier-assignment-results").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic courierAvailabilityRequestsTopic() {
        return TopicBuilder.name("courier-availability-requests").partitions(1).replicas(1).build();
    }
}
