package com.pi.OrderService.config;


import com.pi.OrderService.exception.OrderNotFoundException;
import com.pi.OrderService.model.Order;
import com.pi.OrderService.model.OrderResponseEventMessage;
import com.pi.OrderService.model.OrderStatus;
import com.pi.OrderService.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderResponseListener {

    private final OrderRepository repo;

    @KafkaListener(topics = "order-response-topic", groupId = "order-service")
    @Transactional
    public void onRestaurantResponse(OrderResponseEventMessage msg) {
        System.out.println("Réponse reçue : " + msg);

        Order order = repo.findById(msg.getOrderId())
                .orElseThrow(() -> new OrderNotFoundException(msg.getOrderId()));

        order.setStatus(msg.isAvailable() ? OrderStatus.APPROVED : OrderStatus.REJECTED);
        repo.save(order);
    }
}