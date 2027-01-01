package com.pi.paymentservice.service;

import com.pi.paymentservice.dto.PaymentRequest;
import com.pi.paymentservice.dto.PaymentResponse;
import com.pi.paymentservice.entity.Payment;
import com.pi.paymentservice.entity.PaymentStatus;
import com.pi.paymentservice.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@Transactional
public class PaymentService {
    private final PaymentRepository repository;

    public PaymentService(PaymentRepository repository) { this.repository = repository; }

    public PaymentResponse request(PaymentRequest request) {
        var existing = repository.findByOrderId(request.orderId());
        if (existing.isPresent()) {
            Payment payment = existing.get();
            if (!payment.getCustomerId().equals(request.customerId()) || !payment.getAmount().equals(request.amount())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A payment request already exists for this order");
            }
            return response(payment);
        }
        Payment payment = new Payment();
        payment.setOrderId(request.orderId());
        payment.setCustomerId(request.customerId());
        payment.setAmount(request.amount());
        payment.setMethod(request.method());
        payment.setStatus(PaymentStatus.PENDING);
        return response(repository.save(payment));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getByOrder(Long orderId) {
        return repository.findByOrderId(orderId).map(this::response)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found for order " + orderId));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> findAll() {
        return repository.findAll().stream().map(this::response).toList();
    }

    public PaymentResponse updateStatus(Long id, PaymentStatus status) {
        Payment payment = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found: " + id));
        if (payment.getStatus() != PaymentStatus.PENDING
                || (status != PaymentStatus.PAID && status != PaymentStatus.FAILED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only PENDING payments can be marked PAID or FAILED");
        }
        payment.setStatus(status);
        return response(repository.save(payment));
    }

    private PaymentResponse response(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getOrderId(), payment.getCustomerId(),
                payment.getAmount(), payment.getMethod(), payment.getStatus(), payment.getRequestedAt());
    }
}
