package com.pi.OrderService.client;

import com.pi.OrderService.dto.DeliveryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class DeliveryClient {

    private final RestTemplate restTemplate;

    @Value("${courtier.service-name}")
    private String serviceName;

    private String base() {
        return "http://" + serviceName + "/deliveries";
    }

    /** Empty if no delivery has been created for this order yet. */
    public Optional<DeliveryDto> findByOrderId(Long orderId) {
        try {
            return Optional.ofNullable(
                    restTemplate.getForObject(base() + "/order/{orderId}", DeliveryDto.class, orderId));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    public void cancelDelivery(Long deliveryId) {
        restTemplate.put(base() + "/{id}/status?status=CANCELED", null, deliveryId);
    }
}