package com.pi.OrderService.event;

public record DeliveryCanceledEvent(Long orderId, Long deliveryId) {
}