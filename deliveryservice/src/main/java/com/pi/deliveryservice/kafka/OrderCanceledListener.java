package com.pi.deliveryservice.kafka;

import com.pi.deliveryservice.event.OrderCancelledEvent;
import com.pi.deliveryservice.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCanceledListener {

    private final DeliveryService service;

    @KafkaListener(topics = "order-canceled", groupId = "delivery-service",
            properties = "spring.json.value.default.type=com.pi.deliveryservice.event.OrderCancelledEvent")
    public void onOrderCanceled(OrderCancelledEvent event) {
        log.info("Received order-canceled for order {}", event.getId());
        service.cancelByOrderId(event.getId());
    }
}
