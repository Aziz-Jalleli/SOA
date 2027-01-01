package com.pi.courtierservice.kafka;

import com.pi.courtierservice.entity.Courtier;
import com.pi.courtierservice.integration.CourierAssignmentRequest;
import com.pi.courtierservice.integration.CourierAssignmentResult;
import com.pi.courtierservice.repository.CourtierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Component
@RequiredArgsConstructor
public class CourierAssignmentListener {
    private final CourtierRepository courtierRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @KafkaListener(topics = "courier-assignment-requests", groupId = "courtier-service")
    @Transactional
    public void assign(CourierAssignmentRequest request) {
        Courtier courier = courtierRepository.findByDisponibleTrue().stream().findFirst().orElse(null);
        if (courier == null) {
            kafkaTemplate.send("courier-assignment-results", String.valueOf(request.getDeliveryId()),
                    new CourierAssignmentResult(request.getOrderId(), request.getDeliveryId(), false, null,
                            "No available courier"));
            return;
        }

        courier.setDisponible(false);
        courtierRepository.save(courier);
        CourierAssignmentResult result = new CourierAssignmentResult(request.getOrderId(), request.getDeliveryId(),
                true, courier.getCin(), null);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                kafkaTemplate.send("courier-assignment-results", String.valueOf(request.getDeliveryId()), result);
            }
        });
        log.info("Assigned courier {} to delivery {} for order {}", courier.getCin(), request.getDeliveryId(), request.getOrderId());
    }
}
