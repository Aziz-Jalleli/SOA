package com.pi.courtierservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class CourierKafkaConfig {
    @Bean
    public NewTopic assignmentRequestsTopic() {
        return TopicBuilder.name("courier-assignment-requests").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic assignmentResultsTopic() {
        return TopicBuilder.name("courier-assignment-results").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic availabilityRequestsTopic() {
        return TopicBuilder.name("courier-availability-requests").partitions(1).replicas(1).build();
    }
}
