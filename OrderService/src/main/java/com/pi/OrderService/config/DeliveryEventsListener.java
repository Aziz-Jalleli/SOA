package com.pi.OrderService.config;

import com.pi.OrderService.event.DeliveryCanceledEvent;
import com.pi.OrderService.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeliveryEventsListener {

    private final OrderService service;

    @KafkaListener(
            topics = "delivery-events",
            groupId = "order-service",
            properties = "spring.json.value.default.type=com.pi.OrderService.event.DeliveryCanceledEvent"
    )
    public void onDeliveryCanceled(DeliveryCanceledEvent event) {
        log.info("Received DeliveryCanceledEvent: order={}, delivery={}", event.orderId(), event.deliveryId());
        service.handleDeliveryCanceled(event);
    }
}