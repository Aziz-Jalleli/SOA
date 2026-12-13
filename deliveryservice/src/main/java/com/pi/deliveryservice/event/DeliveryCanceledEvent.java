package com.pi.deliveryservice.event;

public record DeliveryCanceledEvent(Long orderId, Long deliveryId) {
}
