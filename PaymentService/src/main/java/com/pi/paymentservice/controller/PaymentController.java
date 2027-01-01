package com.pi.paymentservice.controller;

import com.pi.paymentservice.dto.PaymentRequest;
import com.pi.paymentservice.dto.PaymentResponse;
import com.pi.paymentservice.entity.PaymentStatus;
import com.pi.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/payments")
public class PaymentController {
    private final PaymentService service;
    public PaymentController(PaymentService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse request(@Valid @RequestBody PaymentRequest request) { return service.request(request); }

    @GetMapping("/order/{orderId}")
    public PaymentResponse getByOrder(@PathVariable Long orderId) { return service.getByOrder(orderId); }

    @GetMapping
    public List<PaymentResponse> findAll() { return service.findAll(); }

    @PutMapping("/{id}/status")
    public PaymentResponse updateStatus(@PathVariable Long id, @RequestParam PaymentStatus status) {
        return service.updateStatus(id, status);
    }
}
