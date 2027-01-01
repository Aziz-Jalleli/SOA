package com.pi.OrderService.controller;

import com.pi.OrderService.client.DeliveryClient;
import com.pi.OrderService.dto.DeliveryDto;
import com.pi.OrderService.dto.OrderRequest;
import com.pi.OrderService.dto.OrderResponse;
import com.pi.OrderService.model.OrderSaga;
import com.pi.OrderService.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService service;
    private final DeliveryClient deliveryClient;

    @GetMapping
    public List<OrderResponse> getAllOrders() {
        return service.getAllOrders();
    }

    @GetMapping("/customer/{customerId}")
    public List<OrderResponse> getOrdersForCustomer(@PathVariable Long customerId) {
        return service.getOrdersForCustomer(customerId);
    }

    @GetMapping("/test/{orderId}")
    public ResponseEntity<DeliveryDto> test(@PathVariable Long orderId) {
        return deliveryClient.findByOrderId(orderId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody OrderRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createOrder(req));
    }

    @GetMapping("/{id}")
    public OrderResponse getOrder(@PathVariable Long id) {
        return service.getOrder(id);
    }

    @GetMapping("/{id}/saga")
    public OrderSaga getSaga(@PathVariable Long id) {
        return service.getSaga(id);
    }

    @GetMapping("/restaurant/{restaurantId}/{id}")
    public OrderResponse getRestaurantOrder(@PathVariable Long restaurantId, @PathVariable Long id) {
        return service.getOrderForRestaurant(restaurantId, id);
    }

    @GetMapping("/restaurant/{restaurantId}/{id}/saga")
    public OrderSaga getRestaurantOrderSaga(@PathVariable Long restaurantId, @PathVariable Long id) {
        return service.getSagaForRestaurant(restaurantId, id);
    }

    @PutMapping("/{id}/cancel")
    public OrderResponse cancelOrder(@PathVariable Long id) {
        return service.cancelOrder(id);
    }

    @PutMapping("/{id}")
    public OrderResponse reviseOrder(@PathVariable Long id, @Valid @RequestBody OrderRequest req) {
        return service.reviseOrder(id, req);
    }
}
