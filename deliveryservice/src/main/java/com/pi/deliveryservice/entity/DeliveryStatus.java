package com.pi.deliveryservice.entity;

public enum DeliveryStatus {
    PENDING,     // created, waiting for a courier
    REJECTED,    // order validation failed before delivery could proceed
    ASSIGNED,    // a courier has been assigned
    PICKED_UP,   // courier picked the order up at the restaurant
    DELIVERED,   // delivered to the customer
    CANCELED
}
