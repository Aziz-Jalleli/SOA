package com.pi.OrderService.config;

import com.pi.OrderService.integration.DeliverySetupResult;
import com.pi.OrderService.integration.KitchenTicketResult;
import com.pi.OrderService.integration.KitchenTicketAcceptedEvent;
import com.pi.OrderService.integration.KitchenTicketCancelResult;
import com.pi.OrderService.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class KitchenAndDeliveryListeners {
    private final OrderService orderService;

    @KafkaListener(topics = "kitchen-ticket-results", groupId = "order-service",
            properties = "spring.json.value.default.type=com.pi.OrderService.integration.KitchenTicketResult")
    public void onKitchenResult(KitchenTicketResult event) {
        log.info("Kitchen ticket result for order {}: created={}", event.getOrderId(), event.isCreated());
        orderService.handleKitchenResult(event);
    }

    @KafkaListener(topics = "kitchen-ticket-accepted", groupId = "order-service",
            properties = "spring.json.value.default.type=com.pi.OrderService.integration.KitchenTicketAcceptedEvent")
    public void onKitchenAccepted(KitchenTicketAcceptedEvent event) {
        log.info("Kitchen accepted ticket {} for order {}", event.getTicketId(), event.getOrderId());
        orderService.handleKitchenAccepted(event);
    }

    @KafkaListener(topics = "kitchen-ticket-cancel-results", groupId = "order-service",
            properties = "spring.json.value.default.type=com.pi.OrderService.integration.KitchenTicketCancelResult")
    public void onKitchenCancellationResult(KitchenTicketCancelResult event) {
        log.info("Kitchen compensation for order {}: canceled={}", event.getOrderId(), event.isCanceled());
        orderService.handleKitchenCancellationResult(event);
    }

    @KafkaListener(topics = "delivery-setup-results", groupId = "order-service",
            properties = "spring.json.value.default.type=com.pi.OrderService.integration.DeliverySetupResult")
    public void onDeliverySetupResult(DeliverySetupResult event) {
        log.info("Delivery setup result for order {}: created={}", event.getOrderId(), event.isCreated());
        orderService.handleDeliverySetupResult(event);
    }
}
