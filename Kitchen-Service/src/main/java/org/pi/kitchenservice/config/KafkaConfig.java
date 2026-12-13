package org.pi.kitchenservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {
    @Bean
    public NewTopic kitchenTicketRequestsTopic() {
        return TopicBuilder.name("kitchen-ticket-requests").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic kitchenTicketResultsTopic() {
        return TopicBuilder.name("kitchen-ticket-results").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic kitchenTicketAcceptedTopic() {
        return TopicBuilder.name("kitchen-ticket-accepted").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic kitchenTicketCancelRequestsTopic() {
        return TopicBuilder.name("kitchen-ticket-cancel-requests").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic kitchenTicketCancelResultsTopic() {
        return TopicBuilder.name("kitchen-ticket-cancel-results").partitions(1).replicas(1).build();
    }
}
