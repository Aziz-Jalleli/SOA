package com.pi.customerservice.client;

import com.pi.customerservice.dto.DeliveryResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "delivery-service", url = "${services.delivery-url}")
public interface DeliveryClient {
    @GetMapping("/deliveries/order/{orderId}")
    DeliveryResponse getByOrder(@PathVariable("orderId") Long orderId);
    @PutMapping("/deliveries/{deliveryId}/status")
    DeliveryResponse updateStatus(@PathVariable("deliveryId") Long deliveryId,
                                  @RequestParam("status") String status);
}
