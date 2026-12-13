package com.pi.deliveryservice.config;

import com.pi.deliveryservice.dto.DeliveryResponse;
import com.pi.deliveryservice.entity.Delivery;
import com.pi.deliveryservice.entity.DeliveryStatus;
import com.pi.deliveryservice.event.DeliveryCreatedEventMessage;
import com.pi.deliveryservice.event.DeliveryResponseEventMessage;
import com.pi.deliveryservice.exception.BusinessException;
import com.pi.deliveryservice.exception.ResourceNotFoundException;
import com.pi.deliveryservice.repository.DeliveryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class DeliveryResponseListener {

    private final DeliveryRepository repo;
    @Autowired
    KafkaTemplate<String, DeliveryResponseEventMessage> kafkaTemplate;

    @KafkaListener(topics = "deliveryResponse", groupId = "delivery-service",
            properties = "spring.json.value.default.type: com.pi.deliveryservice.event.DeliveryResponseEventMessage")
    @Transactional
    public void onDeliveryCreated(DeliveryResponseEventMessage msg) {
        System.out.println("Réponse reçue : " + msg);
        Delivery d = repo.findById(msg.getDeliveryId())
                .orElseThrow(() -> new BusinessException("A delivery already exists for order "+msg.getDeliveryId()));
        System.out.println(d);
        System.out.println("aaaaaaaaaaaaaaaaaaaaaa"+" "+msg.isExists());

        d.setStatus(msg.isExists() ? DeliveryStatus.PENDING : DeliveryStatus.REJECTED);
        repo.save(d);

    }
}
