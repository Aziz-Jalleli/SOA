package com.pi.courtierservice.kafka;

import com.pi.courtierservice.integration.CourierAvailabilityRequest;
import com.pi.courtierservice.repository.CourtierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class CourierAvailabilityListener {
    private final CourtierRepository courtierRepository;

    @KafkaListener(topics = "courier-availability-requests", groupId = "courtier-service",
            properties = "spring.json.value.default.type=com.pi.courtierservice.integration.CourierAvailabilityRequest")
    @Transactional
    public void updateAvailability(CourierAvailabilityRequest request) {
        courtierRepository.findById(request.getCourierCin()).ifPresentOrElse(courier -> {
            courier.setDisponible(request.isAvailable());
            courtierRepository.save(courier);
            log.info("Courier {} availability set to {}", courier.getCin(), request.isAvailable());
        }, () -> log.warn("Availability update for unknown courier {}", request.getCourierCin()));
    }
}
