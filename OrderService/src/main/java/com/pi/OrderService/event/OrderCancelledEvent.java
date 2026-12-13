package com.pi.OrderService.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data @NoArgsConstructor @AllArgsConstructor
public class OrderCancelledEvent {
    private Long id;
    private String msg;
}
