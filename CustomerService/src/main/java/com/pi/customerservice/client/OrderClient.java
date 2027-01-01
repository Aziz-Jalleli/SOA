package com.pi.customerservice.client;

import com.pi.customerservice.dto.OrderRequest;
import com.pi.customerservice.dto.OrderResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.List;

@FeignClient(name = "order-service", url = "${services.order-url}")
public interface OrderClient {
    @PostMapping("/orders")
    OrderResponse create(@RequestBody OrderRequest request);
    @GetMapping("/orders/{orderId}")
    OrderResponse get(@PathVariable("orderId") Long orderId);
    @GetMapping("/orders/customer/{customerId}")
    List<OrderResponse> findByCustomer(@PathVariable("customerId") Long customerId);
    @PutMapping("/orders/{orderId}/cancel")
    OrderResponse cancel(@PathVariable("orderId") Long orderId);
}
