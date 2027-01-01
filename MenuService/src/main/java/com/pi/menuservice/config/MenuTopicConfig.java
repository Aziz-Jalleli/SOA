package com.pi.menuservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class MenuTopicConfig {
    @Bean
    public NewTopic menuValidationRequests() {
        return TopicBuilder.name("menu-validation-requests").partitions(1).replicas(1).build();
    }
    @Bean
    public NewTopic menuValidationResults() {
        return TopicBuilder.name("menu-validation-results").partitions(1).replicas(1).build();
    }
}
