package com.pi.deliveryservice.service.impl;

import com.pi.deliveryservice.dto.DeliveryRequest;
import com.pi.deliveryservice.dto.DeliveryResponse;
import com.pi.deliveryservice.entity.Delivery;
import com.pi.deliveryservice.entity.DeliveryStatus;
import com.pi.deliveryservice.exception.BusinessException;
import com.pi.deliveryservice.exception.ResourceNotFoundException;
import com.pi.deliveryservice.mapper.DeliveryMapper;
import com.pi.deliveryservice.repository.DeliveryRepository;
import com.pi.deliveryservice.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DeliveryServiceImpl implements DeliveryService {

    private final DeliveryRepository repository;
    private final DeliveryMapper mapper;

    @Override
    public DeliveryResponse createDelivery(DeliveryRequest request) {
        if (repository.existsByOrderId(request.orderId())) {
            throw new BusinessException("A delivery already exists for order " + request.orderId());
        }
        return mapper.toResponse(repository.save(mapper.toEntity(request)));
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryResponse getById(Long id) {
        return mapper.toResponse(find(id));
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryResponse getByOrderId(Long orderId) {
        return repository.findByOrderId(orderId)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No delivery for order " + orderId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryResponse> getAll(DeliveryStatus status) {
        List<Delivery> list = (status == null) ? repository.findAll() : repository.findByStatus(status);
        return list.stream().map(mapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryResponse> getByCourier(String courierCin) {
        return repository.findByCourierCin(courierCin).stream().map(mapper::toResponse).toList();
    }

    @Override
    public DeliveryResponse assignCourier(Long id, String courierCin) {
        Delivery d = find(id);
        if (d.getStatus() != DeliveryStatus.PENDING) {
            throw new BusinessException("Only a PENDING delivery can be assigned (current: " + d.getStatus() + ")");
        }
        d.setCourierCin(courierCin);
        d.setStatus(DeliveryStatus.ASSIGNED);
        d.setAssignedAt(LocalDateTime.now());
        return mapper.toResponse(repository.save(d));
    }

    @Override
    public DeliveryResponse updateStatus(Long id, DeliveryStatus status) {
        Delivery d = find(id);
        DeliveryStatus current = d.getStatus();

        switch (status) {
            case PICKED_UP -> {
                if (current != DeliveryStatus.ASSIGNED) {
                    throw new BusinessException("Delivery must be ASSIGNED to be picked up (current: " + current + ")");
                }
                d.setPickedUpTime(LocalDateTime.now());
            }
            case DELIVERED -> {
                if (current != DeliveryStatus.PICKED_UP) {
                    throw new BusinessException("Delivery must be PICKED_UP to be delivered (current: " + current + ")");
                }
                d.setDeliveredTime(LocalDateTime.now());
            }
            case CANCELED -> {
                if (current == DeliveryStatus.DELIVERED || current == DeliveryStatus.CANCELED) {
                    throw new BusinessException("Cannot cancel a delivery that is " + current);
                }
            }
            default -> throw new BusinessException(
                    "Status " + status + " cannot be set here, use PUT /deliveries/{id}/assign to assign a courier");
        }

        d.setStatus(status);
        return mapper.toResponse(repository.save(d));
    }

    private Delivery find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery not found: " + id));
    }
}