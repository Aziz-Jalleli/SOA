package com.pi.OrderService.dto;

public enum DeliveryStatus {
    PENDING,     // created, waiting for a courier
    ASSIGNED,    // a courier has been assigned
    PICKED_UP,   // courier picked the order up at the restaurant
    DELIVERED,   // delivered to the customer
    CANCELED
}