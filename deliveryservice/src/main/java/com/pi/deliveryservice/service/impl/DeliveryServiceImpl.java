package com.pi.deliveryservice.service.impl;

import com.pi.deliveryservice.dto.DeliveryRequest;
import com.pi.deliveryservice.dto.DeliveryResponse;
import com.pi.deliveryservice.entity.Delivery;
import com.pi.deliveryservice.entity.DeliveryStatus;
import com.pi.deliveryservice.event.DeliveryCanceledEvent;
import com.pi.deliveryservice.integration.CourierAssignmentResult;
import com.pi.deliveryservice.integration.CourierAvailabilityRequest;
import com.pi.deliveryservice.integration.DeliverySetupResult;
import com.pi.deliveryservice.exception.BusinessException;
import com.pi.deliveryservice.exception.ResourceNotFoundException;
import com.pi.deliveryservice.mapper.DeliveryMapper;
import com.pi.deliveryservice.repository.DeliveryRepository;
import com.pi.deliveryservice.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;

import static com.pi.deliveryservice.config.KafkaTopicConfig.DELIVERY_EVENTS_TOPIC;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DeliveryServiceImpl implements DeliveryService {

    private final DeliveryRepository repository;
    private final DeliveryMapper mapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;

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
        Delivery saved = repository.save(d);
        updateCourierAvailability(courierCin, false);
        return mapper.toResponse(saved);
    }

    @Override
    public void handleCourierAssignmentResult(CourierAssignmentResult result) {
        Delivery d = repository.findById(result.getDeliveryId()).orElse(null);
        if (d == null || d.getStatus() != DeliveryStatus.PENDING) {
            log.warn("Ignoring courier assignment result for delivery {}", result.getDeliveryId());
            return;
        }

        boolean assigned = result.isAssigned();
        if (assigned) {
            d.setCourierCin(result.getCourierCin());
            d.setStatus(DeliveryStatus.ASSIGNED);
            d.setAssignedAt(LocalDateTime.now());
        } else {
            d.setStatus(DeliveryStatus.REJECTED);
        }
        Delivery saved = repository.save(d);
        DeliverySetupResult setupResult = new DeliverySetupResult(saved.getOrderId(), saved.getId(), assigned,
                saved.getStatus(), result.getReason());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                kafkaTemplate.send("delivery-setup-results", String.valueOf(saved.getOrderId()), setupResult);
            }
        });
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
        Delivery saved = repository.save(d);

        if (status == DeliveryStatus.CANCELED) {
            publishCanceled(saved);
        }
        if ((status == DeliveryStatus.CANCELED || status == DeliveryStatus.DELIVERED)
                && saved.getCourierCin() != null) {
            releaseCourier(saved.getCourierCin());
        }
        return mapper.toResponse(saved);
    }

    @Override
    public DeliveryResponse updateStatusForCourier(Long id, String courierCin, DeliveryStatus status) {
        Delivery delivery = find(id);
        if (delivery.getCourierCin() == null || !delivery.getCourierCin().equals(courierCin)) {
            throw new BusinessException("Delivery is not assigned to this courier");
        }
        return updateStatus(id, status);
    }

    @Override
    public void cancelByOrderId(Long orderId) {
        Delivery d = repository.findByOrderId(orderId).orElse(null);

        if (d == null) {
            log.info("Order {} canceled but has no delivery, nothing to do", orderId);
            return;
        }
        if (d.getStatus() == DeliveryStatus.CANCELED) {
            log.info("Delivery {} for order {} already CANCELED, ignoring duplicate event", d.getId(), orderId);
            return;
        }
        if (d.getStatus() == DeliveryStatus.PICKED_UP || d.getStatus() == DeliveryStatus.DELIVERED) {
            log.warn("Order {} canceled but delivery {} is already {}, not canceling", orderId, d.getId(), d.getStatus());
            return;
        }

        d.setStatus(DeliveryStatus.CANCELED);
        Delivery saved = repository.save(d);
        log.info("Delivery {} canceled for order {}", saved.getId(), orderId);

        publishCanceled(saved);
        if (saved.getCourierCin() != null) {
            releaseCourier(saved.getCourierCin());
        }
    }

    private void publishCanceled(Delivery d) {
        DeliveryCanceledEvent event = new DeliveryCanceledEvent(d.getOrderId(), d.getId());
        String key = String.valueOf(d.getOrderId());

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                kafkaTemplate.send(DELIVERY_EVENTS_TOPIC, key, event);
            }
        });
    }

    private void releaseCourier(String courierCin) {
        updateCourierAvailability(courierCin, true);
    }

    private void updateCourierAvailability(String courierCin, boolean available) {
        String key = courierCin;
        CourierAvailabilityRequest event = new CourierAvailabilityRequest(courierCin, available);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                kafkaTemplate.send("courier-availability-requests", key, event);
            }
        });
    }

    private Delivery find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery not found: " + id));
    }
}
