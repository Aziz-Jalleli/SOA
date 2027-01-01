package com.pi.customerservice.controller;

import com.pi.customerservice.dto.*;
import com.pi.customerservice.service.CustomerService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/customers")
public class CustomerController {
    private final CustomerService service;
    public CustomerController(CustomerService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CustomerRequest request) { return service.create(request); }

    @GetMapping
    public List<CustomerResponse> findAll() { return service.findAll(); }

    @GetMapping("/{customerId}")
    public CustomerResponse findById(@PathVariable Long customerId) { return service.findById(customerId); }

    @PutMapping("/{customerId}")
    public CustomerResponse update(@PathVariable Long customerId, @Valid @RequestBody CustomerRequest request) {
        return service.update(customerId, request);
    }

    @DeleteMapping("/{customerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long customerId) { service.delete(customerId); }

    @GetMapping("/{customerId}/restaurants")
    public List<RestaurantCatalogItem> catalog(@PathVariable Long customerId,
                                               @RequestParam(required = false) String ville) {
        service.findById(customerId);
        return service.catalog(ville);
    }

    @PostMapping("/{customerId}/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(@PathVariable Long customerId, @Valid @RequestBody PlaceOrderRequest request) {
        return service.placeOrder(customerId, request);
    }

    @GetMapping("/{customerId}/orders")
    public List<OrderResponse> getOrders(@PathVariable Long customerId) {
        return service.getOrders(customerId);
    }

    @GetMapping("/{customerId}/orders/{orderId}")
    public OrderResponse getOrder(@PathVariable Long customerId, @PathVariable Long orderId) {
        return service.getOrder(customerId, orderId);
    }

    @PutMapping("/{customerId}/orders/{orderId}/cancel")
    public OrderResponse cancelOrder(@PathVariable Long customerId, @PathVariable Long orderId) {
        return service.cancelOrder(customerId, orderId);
    }

    @PostMapping("/{customerId}/orders/{orderId}/payment")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse requestPayment(@PathVariable Long customerId, @PathVariable Long orderId,
                                          @Valid @RequestBody PaymentMethodRequest request) {
        return service.requestPayment(customerId, orderId, request);
    }

    @GetMapping("/{customerId}/orders/{orderId}/payment")
    public PaymentResponse getPayment(@PathVariable Long customerId, @PathVariable Long orderId) {
        return service.getPayment(customerId, orderId);
    }

    @GetMapping("/{customerId}/orders/{orderId}/delivery")
    public DeliveryResponse trackDelivery(@PathVariable Long customerId, @PathVariable Long orderId) {
        return service.trackDelivery(customerId, orderId);
    }

    @PutMapping("/{customerId}/orders/{orderId}/delivery/confirm")
    public DeliveryResponse confirmDelivery(@PathVariable Long customerId, @PathVariable Long orderId) {
        return service.confirmDelivery(customerId, orderId);
    }
}
