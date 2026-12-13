package com.pi.OrderService.config;


import com.pi.OrderService.deliveryservice.event.DeliveryCreatedEventMessage;
import com.pi.OrderService.deliveryservice.event.DeliveryResponseEventMessage;
import com.pi.OrderService.event.OrderCreatedEventMessage;
import com.pi.OrderService.exception.OrderNotFoundException;
import com.pi.OrderService.model.Order;
import com.pi.OrderService.event.OrderResponseEventMessage;
import com.pi.OrderService.model.OrderStatus;
import com.pi.OrderService.repository.OrderRepository;
import com.pi.OrderService.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class DeliveryCheckListener {

    private final OrderRepository repo;
    private final OrderService service;
    @Autowired
    KafkaTemplate<String, DeliveryResponseEventMessage> kafkaTemplate;

    @KafkaListener(topics = "delivery", groupId = "order-service", properties = "spring.json.value.default.type: com.pi.OrderService.deliveryservice.event.DeliveryCreatedEventMessage")
    @Transactional
    public void onDeliveryCreated(DeliveryCreatedEventMessage msg) {
        System.out.println("Réponse reçue : " + msg);
        Boolean exists = repo.existsById(msg.getOrderId());
        DeliveryResponseEventMessage event = new DeliveryResponseEventMessage(
                msg.getOrderId(),
                msg.getDeliveryId(),
                exists
        );

        kafkaTemplate.send("deliveryResponse", String.valueOf(msg.getDeliveryId()), event);
    }
}