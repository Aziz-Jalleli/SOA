package com.pi.deliveryservice.kafka;

import com.pi.deliveryservice.dto.DeliveryRequest;
import com.pi.deliveryservice.entity.DeliveryStatus;
import com.pi.deliveryservice.integration.DeliverySetupRequest;
import com.pi.deliveryservice.integration.DeliverySetupResult;
import com.pi.deliveryservice.integration.CourierAssignmentRequest;
import com.pi.deliveryservice.integration.CourierAssignmentResult;
import com.pi.deliveryservice.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeliverySetupListener {
    private final DeliveryService deliveryService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @KafkaListener(topics = "delivery-setup-requests", groupId = "delivery-service",
            properties = "spring.json.value.default.type=com.pi.deliveryservice.integration.DeliverySetupRequest")
    public void onDeliverySetup(DeliverySetupRequest event) {
        try {
            var delivery = deliveryService.createDelivery(new DeliveryRequest(event.getOrderId(), event.getTicketId(),
                    event.getRestaurantId(), event.getConsumerId(), event.getDeliveryAddress()));
            kafkaTemplate.send("courier-assignment-requests", String.valueOf(delivery.id()),
                    new CourierAssignmentRequest(event.getOrderId(), delivery.id()));
        } catch (RuntimeException ex) {
            log.error("Could not set up delivery for order {}", event.getOrderId(), ex);
            kafkaTemplate.send("delivery-setup-results", String.valueOf(event.getOrderId()),
                    new DeliverySetupResult(event.getOrderId(), null, false, null, ex.getMessage()));
        }
    }

    @KafkaListener(topics = "courier-assignment-results", groupId = "delivery-service",
            properties = "spring.json.value.default.type=com.pi.deliveryservice.integration.CourierAssignmentResult")
    public void onCourierAssignmentResult(CourierAssignmentResult result) {
        deliveryService.handleCourierAssignmentResult(result);
    }
}
