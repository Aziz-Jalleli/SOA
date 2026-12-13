package com.pi.deliveryservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class OrderCancelledEvent {
    private Long id;   // the order id
    private String msg;
}