package com.pi.OrderService.config;


import com.pi.OrderService.event.OrderResponseEventMessage;
import com.pi.OrderService.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderResponseListener {

    private final OrderService orderService;

    @KafkaListener(topics = "order-response-topic", groupId = "order-service")
    @Transactional
    public void onRestaurantResponse(OrderResponseEventMessage msg) {
        System.out.println("Réponse reçue : " + msg);

        orderService.handleRestaurantResponse(msg);
    }
}
