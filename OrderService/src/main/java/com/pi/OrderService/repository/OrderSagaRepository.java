package com.pi.OrderService.repository;

import com.pi.OrderService.model.OrderSaga;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderSagaRepository extends JpaRepository<OrderSaga, Long> {
    Optional<OrderSaga> findByOrderId(Long orderId);
}
