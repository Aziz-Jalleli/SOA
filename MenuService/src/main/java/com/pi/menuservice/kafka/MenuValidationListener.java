package com.pi.menuservice.kafka;

import com.pi.menuservice.event.MenuValidationRequest;
import com.pi.menuservice.event.MenuValidationResult;
import com.pi.menuservice.repository.MenuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MenuValidationListener {
    private final MenuRepository menuRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @KafkaListener(topics = "menu-validation-requests", groupId = "menu-service")
    public void validate(MenuValidationRequest request) {
        Long missingMenu = request.getMenuIds().stream()
                .filter(id -> !menuRepository.findByIdAndRestaurantId(id, request.getRestaurantId()).isPresent())
                .findFirst().orElse(null);
        boolean available = missingMenu == null;
        String reason = available ? "OK" : "Menu " + missingMenu + " indisponible pour le restaurant " + request.getRestaurantId();
        kafkaTemplate.send("menu-validation-results", String.valueOf(request.getOrderId()),
                new MenuValidationResult(request.getOrderId(), request.getRestaurantId(), available, reason));
    }
}
