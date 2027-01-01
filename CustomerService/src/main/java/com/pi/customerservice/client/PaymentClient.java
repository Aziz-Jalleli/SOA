package com.pi.customerservice.client;

import com.pi.customerservice.dto.PaymentResponse;
import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "payment-service", url = "${services.payment-url}")
public interface PaymentClient {
    @PostMapping("/payments")
    PaymentResponse request(@RequestBody PaymentRequest request);
    @GetMapping("/payments/order/{orderId}")
    PaymentResponse getByOrder(@PathVariable("orderId") Long orderId);
    record PaymentRequest(Long orderId, Long customerId, BigDecimal amount, String method) { }
}
